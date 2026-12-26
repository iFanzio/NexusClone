package io.nexusclone.vault

import android.content.Context
import android.util.Base64
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.CookieSessionEntry
import io.nexusclone.data.LogEventType
import io.nexusclone.data.NexusPrefs
import io.nexusclone.engine.CloneEngineManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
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

    data class VerifiedRobloxUser(val userId: Long, val username: String, val displayName: String)

    suspend fun verifyRobloxCookie(rawCookie: String): Result<VerifiedRobloxUser> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = rawCookie.trim()
            if (clean.isEmpty()) error("Cookie is empty")
            val req = Request.Builder()
                .url("https://users.roblox.com/v1/users/authenticated")
                .header("Cookie", ".ROBLOSECURITY=$clean")
                .header("Accept", "application/json")
                .header("User-Agent", "Roblox/WinInet")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Invalid/expired cookie (HTTP ${resp.code})")
                val json = JSONObject(resp.body?.string() ?: error("Empty response"))
                VerifiedRobloxUser(
                    userId = json.getLong("id"),
                    username = json.getString("name"),
                    displayName = json.optString("displayName", json.getString("name"))
                )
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
        passphrase: String = ""
    ): CookieSessionEntry {
        val clean = rawCookie.trim()
        val key = passphrase.ifBlank { DEFAULT_LOCAL_KEY }
        val encrypted = encrypt(clean, key)
        val preview = if (clean.length > 24) {
            "${clean.take(14)}...${clean.takeLast(6)}"
        } else {
            "***${clean.takeLast(4)}"
        }
        val entry = CookieSessionEntry(
            id = UUID.randomUUID().toString(),
            accountLabel = accountLabel.ifBlank { "Roblox Account" },
            instanceKey = instanceKey,
            cookiePreview = preview,
            encryptedCookie = encrypted
        )
        val prefs = NexusPrefs(context)
        val updated = listOf(entry) + prefs.loadCookies().filterNot { it.id == entry.id }
        prefs.saveCookies(updated)
        ActivityLogStore.log(
            LogEventType.COOKIES,
            "Saved cookie session '${entry.accountLabel}'",
            instanceKey = instanceKey,
            instanceLabel = accountLabel
        )
        return entry
    }

    fun deleteCookieSession(context: Context, id: String) {
        val prefs = NexusPrefs(context)
        val updated = prefs.loadCookies().filterNot { it.id == id }
        prefs.saveCookies(updated)
        ActivityLogStore.log(LogEventType.COOKIES, "Deleted cookie session")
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
                "Applied cookie '${entry.accountLabel}' to $packageName #${userId + 1}",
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
