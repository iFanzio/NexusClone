package io.nexusclone.recovery

import io.nexusclone.data.ActivityLogEntry
import io.nexusclone.data.DiscordAlertConfig
import io.nexusclone.data.LogEventType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object DiscordAlertSender {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    fun dispatchIfEnabled(config: DiscordAlertConfig, entry: ActivityLogEntry) {
        if (!config.enabled || config.webhookUrl.isBlank()) return
        val shouldSend = when {
            entry.isError && config.notifyErrors -> true
            entry.type == LogEventType.SESSION && config.notifySession -> true
            entry.type == LogEventType.RECOVERY && config.notifyRecovery -> true
            entry.type == LogEventType.OCR && config.notifyOcr -> true
            else -> false
        }
        if (!shouldSend) return
        scope.launch {
            sendWebhook(
                webhookUrl = config.webhookUrl,
                deviceNickname = config.deviceNickname.ifBlank { "Android" },
                title = "${entry.type.label} · ${entry.instanceLabel}",
                description = entry.message,
                color = when {
                    entry.isError -> 0xEF4444
                    entry.type == LogEventType.RECOVERY -> 0x00F0FF
                    entry.type == LogEventType.OCR -> 0xF59E0B
                    else -> 0xA855F7
                }
            )
        }
    }

    suspend fun sendTest(config: DiscordAlertConfig): Result<Unit> = withContext(Dispatchers.IO) {
        if (config.webhookUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Webhook URL is empty"))
        }
        sendWebhook(
            webhookUrl = config.webhookUrl,
            deviceNickname = config.deviceNickname.ifBlank { "Android" },
            title = "NexusClone Test Alert",
            description = "Webhook connection verified. Live session, OCR, and recovery alerts will post here.",
            color = 0x10B981
        )
    }

    private fun sendWebhook(
        webhookUrl: String,
        deviceNickname: String,
        title: String,
        description: String,
        color: Int
    ): Result<Unit> {
        return runCatching {
            val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date())

            val embed = JSONObject().apply {
                put("title", title)
                put("description", description)
                put("color", color)
                put("timestamp", iso)
                put("footer", JSONObject().put("text", "NexusClone · $deviceNickname"))
            }
            val payload = JSONObject().apply {
                put("username", "NexusClone [$deviceNickname]")
                put("embeds", JSONArray().put(embed))
            }
            val req = Request.Builder()
                .url(webhookUrl.trim())
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Discord HTTP ${resp.code}")
                }
            }
        }
    }
}
