package io.nexusclone.recovery

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object RobloxServerFinder {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val lastDispatchMs = ConcurrentHashMap<String, Long>()
    private val assignedServers = ConcurrentHashMap<String, String>() // instanceKey -> gameInstanceId
    private const val COOLDOWN_MS = 45_000L

    fun parsePlaceId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.all { it.isDigit() }) return trimmed
        Regex("/games/(\\d+)").find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        Regex("placeId=(\\d+)", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    fun isPrivateServerLink(input: String): Boolean {
        val lower = input.lowercase()
        return lower.contains("privateserverlinkcode") ||
            lower.contains("/share?code=") ||
            lower.contains("linkcode=")
    }

    fun buildStandardJoinUri(target: String): String {
        val trimmed = target.trim()
        if (trimmed.startsWith("roblox://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }
        val placeId = parsePlaceId(trimmed)
        return if (placeId != null) {
            "roblox://experiences/start?placeId=$placeId"
        } else {
            trimmed
        }
    }

    fun isOnCooldown(instanceKey: String): Boolean {
        val last = lastDispatchMs[instanceKey] ?: return false
        return System.currentTimeMillis() - last < COOLDOWN_MS
    }

    fun markDispatched(instanceKey: String) {
        lastDispatchMs[instanceKey] = System.currentTimeMillis()
    }

    fun clearAssignment(instanceKey: String) {
        assignedServers.remove(instanceKey)
    }

    /**
     * Queries Roblox public servers API for quiet/small servers (ascending player count),
     * giving each clone its own distinct quiet server whenever possible.
     */
    suspend fun findLowPlayerServerUri(placeId: String, instanceKey: String = ""): String? = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://games.roblox.com/v1/games/$placeId/servers/Public?sortOrder=Asc&limit=100"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "NexusClone/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string() ?: return@runCatching null
                val data = JSONObject(body).optJSONArray("data") ?: return@runCatching null
                val takenByOthers = assignedServers
                    .filterKeys { it != instanceKey }
                    .values
                    .toSet()

                var fallbackId: String? = null
                for (i in 0 until data.length()) {
                    val srv = data.getJSONObject(i)
                    val playing = srv.optInt("playing", 99)
                    val maxPlayers = srv.optInt("maxPlayers", 1)
                    val id = srv.optString("id", "")
                    if (id.isNotBlank() && playing < maxPlayers && playing <= 4) {
                        if (fallbackId == null) fallbackId = id
                        if (id !in takenByOthers) {
                            if (instanceKey.isNotBlank()) assignedServers[instanceKey] = id
                            return@runCatching "roblox://experiences/start?placeId=$placeId&gameInstanceId=$id"
                        }
                    }
                }
                fallbackId?.let { id ->
                    if (instanceKey.isNotBlank()) assignedServers[instanceKey] = id
                    "roblox://experiences/start?placeId=$placeId&gameInstanceId=$id"
                }
            }
        }.getOrNull()
    }
}
