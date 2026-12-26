package io.nexusclone.recovery

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import io.nexusclone.data.ActivityLogEntry
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.DiscordAlertConfig
import io.nexusclone.data.LiveSessionState
import io.nexusclone.data.LogEventType
import io.nexusclone.data.NexusPrefs
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.CloneEngineManager
import io.nexusclone.engine.SystemTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DiscordAlertSender {
    private const val BANNER_URL =
        "https://raw.githubusercontent.com/iFanzio/NexusClone/main/assets/nexus_banner.png?v=111"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val PNG_MEDIA = "image/png".toMediaType()
    private var reportJob: Job? = null

    fun startReportScheduler(context: Context) {
        if (reportJob?.isActive == true) return
        val appCtx = context.applicationContext
        reportJob = scope.launch {
            while (isActive) {
                val cfg = NexusPrefs(appCtx).loadDiscordConfig()
                val intervalMin = cfg.reportIntervalMinutes
                if (!cfg.enabled || cfg.webhookUrl.isBlank() || intervalMin <= 0) {
                    delay(30_000L)
                    continue
                }
                delay(intervalMin * 60_000L)
                if (!isActive) break
                val latestCfg = NexusPrefs(appCtx).loadDiscordConfig()
                if (latestCfg.enabled && latestCfg.webhookUrl.isNotBlank() && latestCfg.reportIntervalMinutes > 0) {
                    sendLiveReport(appCtx, latestCfg)
                }
            }
        }
    }

    fun stopReportScheduler() {
        reportJob?.cancel()
        reportJob = null
    }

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
            sendSimpleEmbed(
                webhookUrl = config.webhookUrl,
                deviceNickname = config.deviceNickname.ifBlank { "Android" },
                title = "${entry.type.label} • ${entry.instanceLabel}",
                description = entry.message,
                color = when {
                    entry.isError -> 0xD93848
                    entry.type == LogEventType.RECOVERY -> 0x7B8CFF
                    entry.type == LogEventType.OCR -> 0xC9852C
                    else -> 0x3BA55D
                }
            )
        }
    }

    suspend fun sendLiveReport(context: Context, config: DiscordAlertConfig): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (config.webhookUrl.isBlank()) error("Webhook URL is empty")
                val telemetry = SystemTelemetry.sample(context)
                val clones = CloneEngineManager.getClonedInstances(context)
                val sessions = LiveDisplayManager.sessions.value
                val runningCount = sessions.size
                val totalCount = clones.size.coerceAtLeast(runningCount)
                val nickname = config.deviceNickname.ifBlank { android.os.Build.MODEL ?: "Android" }
                val uptimeStr = SystemTelemetry.formatDuration(telemetry.uptimeMs)
                val timeStr = SimpleDateFormat("MM/dd/yyyy h:mm a", Locale.US).format(Date())

                val cpuBar = buildBar(telemetry.cpuPercent)
                val ramBar = buildBar(telemetry.ramPercent)
                val ramStr = String.format(Locale.US, "%.1f / %.1f GB", telemetry.usedRamGb, telemetry.totalRamGb)

                val clientsBlock = buildString {
                    if (clones.isEmpty() && sessions.isEmpty()) {
                        append("⚫ No clones configured")
                    } else {
                        val allKeys = (clones.map { it.instanceKey } + sessions.keys).distinct()
                        allKeys.forEach { key ->
                            val s = sessions[key]
                            val c = clones.find { it.instanceKey == key }
                            val label = s?.label ?: c?.displayLabel ?: key
                            if (s != null) {
                                val runDur = SystemTelemetry.formatDuration(System.currentTimeMillis() - s.startedAtMs)
                                val ramMb = if (s.memoryMb > 0) s.memoryMb else SystemTelemetry.sampleCloneRamMb(context, s.userId)
                                val ramPct = if (telemetry.totalRamGb > 0f) {
                                    String.format(Locale.US, "%.1f%%", (ramMb / (telemetry.totalRamGb * 1024f)) * 100f)
                                } else "0.0%"
                                appendLine("🟢 **$label**: Running • ⏱ $runDur")
                                appendLine("└▸ Slot #${s.userId + 1} • $ramMb MB • $ramPct")
                            } else {
                                appendLine("⚫ **$label**: Idle")
                                appendLine("└▸ Slot #${(c?.userId ?: 0) + 1} • 0 MB • 0.0%")
                            }
                        }
                    }
                }.trimEnd()

                val description = buildString {
                    appendLine("**$nickname** • Running **$runningCount/$totalCount** • ⏱ Uptime **$uptimeStr**")
                    appendLine()
                    appendLine("❖ **System Telemetry**")
                    appendLine("```")
                    appendLine("CPU  $cpuBar  ${telemetry.cpuPercent}% (${telemetry.cpuCores} cores)")
                    appendLine("RAM  $ramBar  ${telemetry.ramPercent}% ($ramStr)")
                    appendLine("```")
                    appendLine("❖ **Active Clients**")
                    append(clientsBlock)
                }

                val screenshotBytes = if (config.includeScreenshot) {
                    buildCompositeScreenshot(sessions.values.toList())
                } else null

                val bannerEmbed = JSONObject().apply {
                    put("color", 0xE5E7EB)
                    put("image", JSONObject().put("url", BANNER_URL))
                }

                val reportEmbed = JSONObject().apply {
                    put("title", "NexusClone • Live Report")
                    put("description", description)
                    put("color", if (runningCount > 0) 0x3BA55D else 0x7B8CFF)
                    if (screenshotBytes != null) {
                        put("image", JSONObject().put("url", "attachment://live_report.png"))
                    }
                    val intervalLabel = if (config.reportIntervalMinutes > 0) "Every ${config.reportIntervalMinutes}m" else "Manual"
                    put("footer", JSONObject().put("text", "NexusClone • $intervalLabel | $timeStr"))
                }

                val payload = JSONObject().apply {
                    put("username", "NexusClone")
                    put("embeds", JSONArray().put(bannerEmbed).put(reportEmbed))
                }

                val request = if (screenshotBytes != null) {
                    val multipart = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("payload_json", payload.toString())
                        .addFormDataPart(
                            "files[0]",
                            "live_report.png",
                            screenshotBytes.toRequestBody(PNG_MEDIA)
                        )
                        .build()
                    Request.Builder().url(config.webhookUrl.trim()).post(multipart).build()
                } else {
                    Request.Builder()
                        .url(config.webhookUrl.trim())
                        .post(payload.toString().toRequestBody(JSON_MEDIA))
                        .build()
                }

                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("Discord HTTP ${resp.code}")
                }
            }
        }

    suspend fun sendTest(context: Context, config: DiscordAlertConfig): Result<Unit> {
        return sendLiveReport(context, config)
    }

    private fun buildBar(percent: Int): String {
        val filled = (percent.coerceIn(0, 100) / 10).coerceIn(0, 10)
        return "▰".repeat(filled) + "▱".repeat(10 - filled)
    }

    private fun buildCompositeScreenshot(sessions: List<LiveSessionState>): ByteArray? {
        val frames = sessions.mapNotNull { s -> s.lastFrame?.takeIf { !it.isRecycled } }
        if (frames.isEmpty()) return null
        return runCatching {
            val cols = if (frames.size == 1) 1 else 2
            val rows = (frames.size + cols - 1) / cols
            val tileW = 420
            val tileH = 260
            val pad = 8
            val totalW = cols * tileW + (cols + 1) * pad
            val totalH = rows * tileH + (rows + 1) * pad
            val out = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.parseColor("#181A24"))
            frames.forEachIndexed { idx, bmp ->
                val r = idx / cols
                val c = idx % cols
                val left = pad + c * (tileW + pad)
                val top = pad + r * (tileH + pad)
                val scale = minOf(tileW.toFloat() / bmp.width, tileH.toFloat() / bmp.height)
                val dw = (bmp.width * scale).toInt()
                val dh = (bmp.height * scale).toInt()
                val dl = left + (tileW - dw) / 2
                val dt = top + (tileH - dh) / 2
                canvas.drawBitmap(bmp, null, Rect(dl, dt, dl + dw, dt + dh), null)
            }
            val baos = ByteArrayOutputStream()
            out.compress(Bitmap.CompressFormat.PNG, 90, baos)
            out.recycle()
            baos.toByteArray()
        }.getOrNull()
    }

    private fun sendSimpleEmbed(
        webhookUrl: String,
        deviceNickname: String,
        title: String,
        description: String,
        color: Int
    ): Result<Unit> {
        return runCatching {
            val embed = JSONObject().apply {
                put("title", title)
                put("description", description)
                put("color", color)
                put("footer", JSONObject().put("text", "NexusClone • $deviceNickname"))
            }
            val payload = JSONObject().apply {
                put("username", "NexusClone")
                put("embeds", JSONArray().put(embed))
            }
            val req = Request.Builder()
                .url(webhookUrl.trim())
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Discord HTTP ${resp.code}")
            }
        }
    }
}
