package io.nexusclone.recovery

import android.content.Context
import io.nexusclone.data.ActivityLogEntry
import io.nexusclone.data.DiscordAlertConfig
import io.nexusclone.data.InstanceStatus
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
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DiscordAlertSender {
    private const val BANNER_URL =
        "https://raw.githubusercontent.com/iFanzio/NexusClone/main/assets/nexus_banner.png?v=200"
    private const val AVATAR_URL =
        "https://raw.githubusercontent.com/iFanzio/NexusClone/main/assets/nexus_avatar.png?v=200"
    private const val IS_COMPONENTS_V2 = 1 shl 15 // 32768
    private const val ACCENT_CHROME = 0xE5E7EB
    private const val ACCENT_CRITICAL = 0xEF4444
    private const val ACCENT_WARNING = 0xF59E0B

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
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

    @Suppress("UNUSED_PARAMETER")
    fun dispatchIfEnabled(config: DiscordAlertConfig, entry: ActivityLogEntry) {
        // Session join/launch logs are never spammed to Discord.
    }

    /**
     * Posts a clean Components V2 Problem Alert ONLY when something goes wrong
     * (Account Locked/Banned/Warned/Signed Out, or Repeated Disconnects).
     */
    fun sendProblemAlert(
        config: DiscordAlertConfig,
        title: String,
        accountName: String,
        detail: String,
        isCritical: Boolean = true
    ) {
        val rawUrl = config.webhookUrl.trim()
        if (!config.enabled || rawUrl.isBlank()) return
        scope.launch {
            runCatching {
                val nickname = config.deviceNickname.ifBlank { android.os.Build.MODEL ?: "Android" }
                val timeStr = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date())
                val displayAccount = if (config.spoilerAccountNames) "||$accountName||" else "**$accountName**"
                val icon = if (isCritical) "🔴" else "🟠"
                val accent = if (isCritical) ACCENT_CRITICAL else ACCENT_WARNING

                val payload = JSONObject().apply {
                    put("username", "NexusClone")
                    put("avatar_url", AVATAR_URL)
                    put("flags", IS_COMPONENTS_V2)
                    put(
                        "components",
                        JSONArray().put(
                            JSONObject().apply {
                                put("type", 17)
                                put("accent_color", accent)
                                put(
                                    "components",
                                    JSONArray()
                                        .put(textDisplay("### $icon $title\n**$nickname** · $displayAccount"))
                                        .put(separator())
                                        .put(textDisplay(detail))
                                        .put(separator())
                                        .put(textDisplay("-# NexusClone Alert · $timeStr"))
                                )
                            }
                        )
                    )
                }

                val v2Url = if (rawUrl.contains("?")) "$rawUrl&with_components=true" else "$rawUrl?with_components=true"
                val req = Request.Builder()
                    .url(v2Url)
                    .post(payload.toString().toRequestBody(JSON_MEDIA))
                    .build()
                client.newCall(req).execute().close()
            }
        }
    }

    suspend fun sendLiveReport(context: Context, config: DiscordAlertConfig): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawUrl = config.webhookUrl.trim()
                if (rawUrl.isBlank()) error("Webhook URL is empty")

                val stats = SystemTelemetry.sample(context)
                val clones = CloneEngineManager.getClonedInstances(context)
                val sessions = LiveDisplayManager.sessions.value
                val runningCount = sessions.size
                val totalCount = clones.size.coerceAtLeast(runningCount)
                val nickname = config.deviceNickname.ifBlank { android.os.Build.MODEL ?: "Android" }
                val uptimeStr = SystemTelemetry.formatDuration(stats.uptimeMs)
                val timeStr = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date())
                val intervalLabel = if (config.reportIntervalMinutes > 0) {
                    "Every ${config.reportIntervalMinutes}m"
                } else {
                    "Manual"
                }

                val cpuBar = buildBar(stats.cpuPercent)
                val ramBar = buildBar(stats.ramPercent)
                val ramStr = String.format(Locale.US, "%.1f / %.1f GB", stats.usedRamGb, stats.totalRamGb)

                val clonesBlock = buildString {
                    if (clones.isEmpty() && sessions.isEmpty()) {
                        append("⚫ No clones added yet")
                    } else {
                        val allKeys = (clones.map { it.instanceKey } + sessions.keys).distinct()
                        allKeys.forEach { key ->
                            val s = sessions[key]
                            val c = clones.find { it.instanceKey == key }
                            val rawLabel = s?.label ?: c?.displayLabel ?: key
                            val shownLabel = if (config.spoilerAccountNames) "||$rawLabel||" else "**$rawLabel**"
                            if (s != null) {
                                val runDur = SystemTelemetry.formatDuration(System.currentTimeMillis() - s.startedAtMs)
                                val ramMb = if (s.memoryMb > 0) s.memoryMb else SystemTelemetry.sampleCloneRamMb(context, s.userId)
                                val dot = when (s.instanceStatus) {
                                    InstanceStatus.IN_GAME -> "🟢"
                                    InstanceStatus.TELEPORTING, InstanceStatus.STARTING, InstanceStatus.JOINING -> "🟡"
                                    InstanceStatus.LOCKED, InstanceStatus.BANNED, InstanceStatus.DISCONNECTED -> "🔴"
                                    else -> "🟠"
                                }
                                appendLine("$dot $shownLabel — ${s.instanceStatus.label} · `$runDur` · `$ramMb MB`")
                            } else {
                                appendLine("⚫ $shownLabel — Idle")
                            }
                        }
                    }
                }.trimEnd()

                val headerBlock = "### Live Report\n**$nickname** · **$runningCount / $totalCount** Running · Up **$uptimeStr**"
                val perfBlock = buildString {
                    appendLine("**Performance**")
                    appendLine("`CPU` `$cpuBar` **${stats.cpuPercent}%** · ${stats.cpuCores} Cores")
                    append("`RAM` `$ramBar` **${stats.ramPercent}%** · $ramStr")
                }
                val clonesSection = "**Clones**\n$clonesBlock"
                val footerBlock = "-# NexusClone · $intervalLabel · $timeStr"

                val v2Payload = JSONObject().apply {
                    put("username", "NexusClone")
                    put("avatar_url", AVATAR_URL)
                    put("flags", IS_COMPONENTS_V2)
                    put(
                        "components",
                        JSONArray().put(
                            JSONObject().apply {
                                put("type", 17)
                                put("accent_color", ACCENT_CHROME)
                                put(
                                    "components",
                                    JSONArray()
                                        .put(mediaGallery(BANNER_URL))
                                        .put(separator())
                                        .put(textDisplay(headerBlock))
                                        .put(separator())
                                        .put(textDisplay(perfBlock))
                                        .put(separator())
                                        .put(textDisplay(clonesSection))
                                        .put(separator())
                                        .put(textDisplay(footerBlock))
                                )
                            }
                        )
                    )
                }

                val v2Url = if (rawUrl.contains("?")) "$rawUrl&with_components=true" else "$rawUrl?with_components=true"
                val v2Req = Request.Builder()
                    .url(v2Url)
                    .post(v2Payload.toString().toRequestBody(JSON_MEDIA))
                    .build()

                val v2Success = client.newCall(v2Req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        true
                    } else if (resp.code == 400) {
                        false
                    } else {
                        error("Discord HTTP ${resp.code}")
                    }
                }

                if (!v2Success) {
                    val fallbackDesc = buildString {
                        appendLine("**$nickname** · **$runningCount / $totalCount** Running · Up **$uptimeStr**")
                        appendLine()
                        appendLine(perfBlock)
                        appendLine()
                        append(clonesSection)
                    }
                    val classicEmbed = JSONObject().apply {
                        put("title", "Live Report")
                        put("description", fallbackDesc)
                        put("color", ACCENT_CHROME)
                        put("image", JSONObject().put("url", BANNER_URL))
                        put("footer", JSONObject().put("text", "NexusClone · $intervalLabel · $timeStr"))
                    }
                    val fallbackPayload = JSONObject().apply {
                        put("username", "NexusClone")
                        put("avatar_url", AVATAR_URL)
                        put("embeds", JSONArray().put(classicEmbed))
                    }
                    val fallbackReq = Request.Builder()
                        .url(rawUrl)
                        .post(fallbackPayload.toString().toRequestBody(JSON_MEDIA))
                        .build()
                    client.newCall(fallbackReq).execute().use { resp ->
                        if (!resp.isSuccessful) error("Discord HTTP ${resp.code}")
                    }
                }
            }
        }

    suspend fun sendTest(context: Context, config: DiscordAlertConfig): Result<Unit> {
        return sendLiveReport(context, config)
    }

    private fun mediaGallery(url: String): JSONObject = JSONObject().apply {
        put("type", 12)
        put("items", JSONArray().put(JSONObject().put("media", JSONObject().put("url", url))))
    }

    private fun textDisplay(content: String): JSONObject = JSONObject().apply {
        put("type", 10)
        put("content", content)
    }

    private fun separator(): JSONObject = JSONObject().apply {
        put("type", 14)
        put("divider", true)
        put("spacing", 1)
    }

    private fun buildBar(percent: Int): String {
        val filled = (percent.coerceIn(0, 100) / 10).coerceIn(0, 10)
        return "▰".repeat(filled) + "▱".repeat(10 - filled)
    }
}
