package io.nexusclone.vault

import android.content.Context
import android.util.Base64
import io.nexusclone.data.AccountHealthStatus
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.CookieSessionEntry
import io.nexusclone.data.LogEventType
import io.nexusclone.data.NexusPrefs
import io.nexusclone.engine.CloneEngineManager
import io.nexusclone.recovery.DiscordAlertSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object CookieSessionManager {
    private const val DEFAULT_LOCAL_KEY = "nexusclone-local-vault-v1"
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    data class VerifiedRobloxUser(
        val userId: Long,
        val username: String,
        val displayName: String,
        val healthStatus: AccountHealthStatus = AccountHealthStatus.ACTIVE,
        val statusNote: String = ""
    )

    data class ParsedCookieItem(
        val rawCookie: String,
        val hintLabel: String = ""
    )

    enum class CookieExportFormat(val label: String) {
        COOKIE_LIST("Cookie list"),
        USER_COOKIE("user:cookie"),
        JSON("JSON")
    }

    /**
     * Smart bulk cookie parser: extracts .ROBLOSECURITY tokens from any layout:
     * single cookie, newline/space/comma/semicolon/pipe separated, user:cookie, user:pass:cookie, or JSON.
     */
    fun parseBulkCookies(rawInput: String): List<ParsedCookieItem> {
        val text = rawInput.trim()
        if (text.isEmpty()) return emptyList()
        val results = linkedMapOf<String, ParsedCookieItem>()

        // 1. Try JSON array / object extraction first
        if (text.startsWith("[") || text.startsWith("{")) {
            runCatching {
                val arr = if (text.startsWith("[")) JSONArray(text) else JSONArray().put(JSONObject(text))
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    when (item) {
                        is String -> extractCookieToken(item)?.let { tok ->
                            results.putIfAbsent(tok, ParsedCookieItem(tok))
                        }
                        is JSONObject -> {
                            val raw = item.optString("cookie").ifBlank {
                                item.optString("roblosecurity").ifBlank { item.optString("token") }
                            }
                            val label = item.optString("username").ifBlank { item.optString("label") }
                            extractCookieToken(raw)?.let { tok ->
                                results.putIfAbsent(tok, ParsedCookieItem(tok, label))
                            }
                        }
                    }
                }
            }
            if (results.isNotEmpty()) return results.values.toList()
        }

        // 2. Line-by-line & regex extraction for _|WARNING:-DO-NOT-SHARE-THIS... tokens
        val warningRegex = Regex("_\\|WARNING:-DO-NOT-SHARE-THIS[^\\s,;\"'<>]+")
        for (line in text.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            val matches = warningRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val prefixHint = if (matches.size == 1 && trimmed.contains(":")) {
                    val before = trimmed.substringBefore("_|WARNING:").trimEnd(':', '|', ',', ';', ' ')
                    before.substringBefore(":").trim().takeIf { it.length in 2..32 && !it.contains(" ") } ?: ""
                } else ""
                matches.forEach { m ->
                    val tok = m.value.trim().trimEnd(',', ';', '|', '"', '\'')
                    if (tok.length >= 80) {
                        results.putIfAbsent(tok, ParsedCookieItem(tok, prefixHint))
                    }
                }
                continue
            }

            // Fallback: raw cookie token without warning prefix (e.g. hex/base64 >= 120 chars)
            val tokens = trimmed.split(Regex("[\\s,;|]+"))
            for (part in tokens) {
                val candidate = if (part.contains(":")) part.substringAfterLast(":") else part
                val clean = candidate.trim().trim('"', '\'')
                if (clean.length >= 120 && !clean.contains("http")) {
                    val hint = if (part.contains(":")) part.substringBefore(":").take(32) else ""
                    results.putIfAbsent(clean, ParsedCookieItem(clean, hint))
                }
            }
        }
        return results.values.toList()
    }

    private fun extractCookieToken(raw: String): String? {
        val clean = raw.trim().removePrefix(".ROBLOSECURITY=").trim()
        return clean.takeIf { it.length >= 80 }
    }

    suspend fun verifyRobloxCookie(rawCookie: String): Result<VerifiedRobloxUser> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = rawCookie.trim().removePrefix(".ROBLOSECURITY=").trim()
            if (clean.isEmpty()) error("Cookie is empty")
            val req = Request.Builder()
                .url("https://users.roblox.com/v1/users/authenticated")
                .header("Cookie", ".ROBLOSECURITY=$clean")
                .header("Accept", "application/json")
                .header("User-Agent", "Roblox/WinInet")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 401 || resp.code == 403) {
                    // Check if account is moderated / banned / locked before marking Signed Out
                    val mod = checkModerationEndpoint(clean)
                    if (mod != null) {
                        return@runCatching VerifiedRobloxUser(
                            userId = 0L,
                            username = "Moderated Account",
                            displayName = "Moderated Account",
                            healthStatus = mod.first,
                            statusNote = mod.second
                        )
                    }
                    error("Signed out or invalid cookie (HTTP ${resp.code})")
                }
                if (!resp.isSuccessful) error("Roblox HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string() ?: error("Empty response"))
                val uid = json.getLong("id")
                val uname = json.getString("name")
                val dname = json.optString("displayName", uname)
                val mod = checkModerationEndpoint(clean)
                VerifiedRobloxUser(
                    userId = uid,
                    username = uname,
                    displayName = dname,
                    healthStatus = mod?.first ?: AccountHealthStatus.ACTIVE,
                    statusNote = mod?.second ?: "Active"
                )
            }
        }
    }

    private fun checkModerationEndpoint(cleanCookie: String): Pair<AccountHealthStatus, String>? {
        return runCatching {
            val req = Request.Builder()
                .url("https://usermoderation.roblox.com/v1/not-approved")
                .header("Cookie", ".ROBLOSECURITY=$cleanCookie")
                .header("Accept", "application/json")
                .header("User-Agent", "Roblox/WinInet")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank() || body == "{}") return@runCatching null
                val obj = JSONObject(body)
                val type = obj.optString("punishmentTypeDescription", "").lowercase()
                val msg = obj.optString("messageToUser", "").ifBlank { type }
                val endDate = obj.optString("endDate", "")
                when {
                    type.contains("warn") -> AccountHealthStatus.WARNED to (msg.ifBlank { "Account warning" })
                    type.contains("lock") || msg.lowercase().contains("lock") ->
                        AccountHealthStatus.LOCKED to (msg.ifBlank { "Account locked — sign in on roblox.com" })
                    type.contains("ban") || type.contains("delete") || type.contains("terminat") || obj.has("punishmentId") ->
                        AccountHealthStatus.BANNED to buildString {
                            append(msg.ifBlank { "Account banned" })
                            if (endDate.isNotBlank()) append(" (ends ${endDate.take(10)})")
                        }
                    else -> null
                }
            }
        }.getOrNull()
    }

    suspend fun refreshAccountHealth(context: Context, entry: CookieSessionEntry): CookieSessionEntry =
        withContext(Dispatchers.IO) {
            val raw = decryptCookie(entry).getOrNull() ?: return@withContext entry
            val res = verifyRobloxCookie(raw)
            val now = System.currentTimeMillis()
            val updated = res.fold(
                onSuccess = { u ->
                    entry.copy(
                        accountLabel = if (u.userId > 0L) u.username else entry.accountLabel,
                        robloxUserId = if (u.userId > 0L) u.userId else entry.robloxUserId,
                        healthStatus = u.healthStatus,
                        statusNote = u.statusNote,
                        lastCheckedMs = now
                    )
                },
                onFailure = { err ->
                    val isAuthFail = err.message?.contains("401") == true || err.message?.contains("Signed out") == true
                    if (isAuthFail) {
                        entry.copy(
                            healthStatus = AccountHealthStatus.SIGNED_OUT,
                            statusNote = "Signed out / expired",
                            lastCheckedMs = now
                        )
                    } else {
                        entry.copy(lastCheckedMs = now)
                    }
                }
            )
            val prefs = NexusPrefs(context)
            val all = prefs.loadCookies().map { if (it.id == updated.id) updated else it }
            prefs.saveCookies(all)

            // Fire problem webhook alert if status degraded to Locked / Banned / Warned / Signed Out
            if (updated.healthStatus != entry.healthStatus &&
                updated.healthStatus in setOf(
                    AccountHealthStatus.LOCKED,
                    AccountHealthStatus.BANNED,
                    AccountHealthStatus.WARNED,
                    AccountHealthStatus.SIGNED_OUT
                )
            ) {
                val disc = prefs.loadDiscordConfig()
                if (disc.enabled && disc.alertOnAccountIssue) {
                    DiscordAlertSender.sendProblemAlert(
                        config = disc,
                        title = "Account ${updated.healthStatus.label}",
                        accountName = updated.accountLabel,
                        detail = updated.statusNote.ifBlank { "Status changed to ${updated.healthStatus.label}." },
                        isCritical = updated.healthStatus != AccountHealthStatus.WARNED
                    )
                }
            }
            updated
        }

    fun exportCookies(entries: List<CookieSessionEntry>, format: CookieExportFormat): String {
        val decrypted = entries.mapNotNull { e ->
            decryptCookie(e).getOrNull()?.let { raw -> e to raw }
        }
        return when (format) {
            CookieExportFormat.COOKIE_LIST -> decrypted.joinToString("\n") { it.second }
            CookieExportFormat.USER_COOKIE -> decrypted.joinToString("\n") { (e, raw) -> "${e.accountLabel}:$raw" }
            CookieExportFormat.JSON -> {
                val arr = JSONArray()
                decrypted.forEach { (e, raw) ->
                    arr.put(JSONObject().apply {
                        put("username", e.accountLabel)
                        put("userId", e.robloxUserId)
                        put("status", e.healthStatus.name)
                        put("cookie", raw)
                    })
                }
                arr.toString(2)
            }
        }
    }

    fun listSessions(context: Context): List<CookieSessionEntry> {
        return NexusPrefs(context).loadCookies().sortedByDescending { it.savedAtMs }
    }

    fun saveCookieSession(
        context: Context,
        accountLabel: String,
        instanceKey: String,
        rawCookie: String,
        passphrase: String = "",
        robloxUserId: Long = 0L,
        healthStatus: AccountHealthStatus = AccountHealthStatus.UNKNOWN,
        statusNote: String = ""
    ): CookieSessionEntry {
        val clean = rawCookie.trim().removePrefix(".ROBLOSECURITY=").trim()
        val key = passphrase.ifBlank { DEFAULT_LOCAL_KEY }
        val encrypted = encrypt(clean, key)
        val preview = if (clean.length > 24) {
            "${clean.take(14)}...${clean.takeLast(6)}"
        } else {
            "***${clean.takeLast(4)}"
        }
        val prefs = NexusPrefs(context)
        val existingList = prefs.loadCookies()
        // Replace existing entry if same username or userId
        val existingMatch = existingList.find {
            (robloxUserId > 0L && it.robloxUserId == robloxUserId) ||
                (accountLabel.isNotBlank() && it.accountLabel.equals(accountLabel, ignoreCase = true))
        }
        val entry = CookieSessionEntry(
            id = existingMatch?.id ?: UUID.randomUUID().toString(),
            accountLabel = accountLabel.ifBlank { "Roblox Account" },
            instanceKey = instanceKey.ifBlank { existingMatch?.instanceKey ?: "" },
            cookiePreview = preview,
            encryptedCookie = encrypted,
            savedAtMs = System.currentTimeMillis(),
            robloxUserId = robloxUserId,
            healthStatus = healthStatus,
            statusNote = statusNote,
            lastCheckedMs = if (healthStatus != AccountHealthStatus.UNKNOWN) System.currentTimeMillis() else 0L
        )
        val updated = listOf(entry) + existingList.filterNot { it.id == entry.id }
        prefs.saveCookies(updated)
        ActivityLogStore.log(
            LogEventType.COOKIES,
            "Saved account '${entry.accountLabel}'",
            instanceKey = instanceKey,
            instanceLabel = accountLabel
        )
        return entry
    }

    fun deleteCookieSession(context: Context, id: String) {
        val prefs = NexusPrefs(context)
        val updated = prefs.loadCookies().filterNot { it.id == id }
        prefs.saveCookies(updated)
        ActivityLogStore.log(LogEventType.COOKIES, "Deleted saved account")
    }

    fun deleteCookieSessions(context: Context, ids: Set<String>) {
        if (ids.isEmpty()) return
        val prefs = NexusPrefs(context)
        val updated = prefs.loadCookies().filterNot { it.id in ids }
        prefs.saveCookies(updated)
        ActivityLogStore.log(LogEventType.COOKIES, "Deleted ${ids.size} saved account(s)")
    }

    suspend fun applyCookieToInstance(
        context: Context,
        entry: CookieSessionEntry,
        packageName: String,
        userId: Int,
        passphrase: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val rawCookie = decrypt(entry.encryptedCookie, passphrase.ifBlank { DEFAULT_LOCAL_KEY })
            CloneEngineManager.stopInstance(packageName, userId)
            val dataDir = CloneEngineManager.getVirtualDataDir(packageName, userId)
            val cookieStoreDir = File(dataDir, "files/nexus_cookies").apply { mkdirs() }
            File(cookieStoreDir, "roblosecurity.cookie").writeText(rawCookie)
            ActivityLogStore.log(
                LogEventType.COOKIES,
                "Applied account '${entry.accountLabel}' to $packageName #${userId + 1}",
                instanceKey = "$packageName#$userId",
                instanceLabel = "$packageName #${userId + 1}"
            )
        }
    }

    fun decryptCookie(entry: CookieSessionEntry, passphrase: String = ""): Result<String> {
        return runCatching {
            decrypt(entry.encryptedCookie, passphrase.ifBlank { DEFAULT_LOCAL_KEY })
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 12_000, 256)
        val secret = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }

    private fun encrypt(plainText: String, passphrase: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(passphrase, salt), GCMParameterSpec(128, iv))
        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = salt + iv + cipherText
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String, passphrase: String): String {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        val salt = raw.copyOfRange(0, 16)
        val iv = raw.copyOfRange(16, 28)
        val cipherText = raw.copyOfRange(28, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(passphrase, salt), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }
}
