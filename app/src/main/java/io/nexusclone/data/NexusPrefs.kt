package io.nexusclone.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class NexusPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("nexus_clone_prefs", Context.MODE_PRIVATE)

    var defaultDisplayPreset: DisplayPreset
        get() = DisplayPreset.entries.find { it.name == prefs.getString("display_preset", null) }
            ?: DisplayPreset.BALANCED
        set(value) = prefs.edit().putString("display_preset", value.name).apply()

    var customDisplayConfig: CustomDisplayConfig
        get() = CustomDisplayConfig(
            width = prefs.getInt("custom_disp_w", 480).coerceIn(240, 1440),
            height = prefs.getInt("custom_disp_h", 854).coerceIn(320, 2560),
            dpi = prefs.getInt("custom_disp_dpi", 180).coerceIn(100, 480),
            fps = prefs.getInt("custom_disp_fps", 10).coerceIn(1, 30)
        )
        set(v) = prefs.edit()
            .putInt("custom_disp_w", v.width.coerceIn(240, 1440))
            .putInt("custom_disp_h", v.height.coerceIn(320, 2560))
            .putInt("custom_disp_dpi", v.dpi.coerceIn(100, 480))
            .putInt("custom_disp_fps", v.fps.coerceIn(1, 30))
            .apply()

    fun resolveDisplaySpec(preset: DisplayPreset = defaultDisplayPreset): ResolvedDisplaySpec {
        return if (preset == DisplayPreset.CUSTOM) {
            val c = customDisplayConfig
            ResolvedDisplaySpec(c.width, c.height, c.dpi, c.fps)
        } else {
            ResolvedDisplaySpec(preset.width, preset.height, preset.dpi, preset.fps)
        }
    }

    var liveGridColumns: Int
        get() = prefs.getInt("live_grid_columns", 2).coerceIn(1, 4)
        set(value) = prefs.edit().putInt("live_grid_columns", value.coerceIn(1, 4)).apply()

    var liveViewDetailed: Boolean
        get() = prefs.getBoolean("live_view_detailed", true)
        set(value) = prefs.edit().putBoolean("live_view_detailed", value).apply()

    var themeMode: ThemeMode
        get() = ThemeMode.entries.find { it.name == prefs.getString("theme_mode", null) }
            ?: ThemeMode.LIGHT
        set(value) = prefs.edit().putString("theme_mode", value.name).apply()

    var themePalette: ThemePalette
        get() = ThemePalette.entries.find { it.name == prefs.getString("theme_palette", null) }
            ?: ThemePalette.FISHY_SLATE
        set(value) = prefs.edit().putString("theme_palette", value.name).apply()

    var preferForegroundFallback: Boolean
        get() = prefs.getBoolean("foreground_fallback", false)
        set(value) = prefs.edit().putBoolean("foreground_fallback", value).apply()

    var preferredControlsMode: ControlsMode
        get() = ControlsMode.entries.find { it.name == prefs.getString("controls_mode", null) }
            ?: ControlsMode.SHIZUKU
        set(value) = prefs.edit().putString("controls_mode", value.name).apply()

    var wirelessAdbHost: String
        get() = prefs.getString("adb_host", "127.0.0.1") ?: "127.0.0.1"
        set(value) = prefs.edit().putString("adb_host", value).apply()

    var wirelessAdbPort: Int
        get() = prefs.getInt("adb_port", 0)
        set(value) = prefs.edit().putInt("adb_port", value).apply()

    fun loadRecoveryConfig(): RecoveryConfig {
        val raw = prefs.getString("recovery_config_json", null) ?: return RecoveryConfig()
        return runCatching {
            val obj = JSONObject(raw)
            val targetsMap = mutableMapOf<String, RecoveryTarget>()
            val targetsObj = obj.optJSONObject("targets")
            if (targetsObj != null) {
                val keys = targetsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val t = targetsObj.getJSONObject(k)
                    targetsMap[k] = RecoveryTarget(
                        instanceKey = k,
                        enabled = t.optBoolean("enabled", false),
                        targetUrlOrPlaceId = t.optString("target", ""),
                        isPrivateServer = t.optBoolean("private", false)
                    )
                }
            }
            RecoveryConfig(
                masterEnabled = obj.optBoolean("masterEnabled", false),
                autoJoinOnLaunch = obj.optBoolean("autoJoinOnLaunch", true),
                autoJoinDelaySeconds = obj.optInt("autoJoinDelaySeconds", 8).coerceIn(2, 30),
                ocrDisconnectEnabled = obj.optBoolean("ocrDisconnectEnabled", true),
                unchangedScreenEnabled = obj.optBoolean("unchangedScreenEnabled", true),
                unchangedScreenMinutes = obj.optInt("unchangedScreenMinutes", 5).coerceIn(1, 60),
                preferLowPlayerPublicServers = obj.optBoolean("preferLowPlayerPublicServers", false),
                sharedFallbackTarget = obj.optString("sharedFallbackTarget", ""),
                scheduledRestartMinutes = obj.optInt("scheduledRestartMinutes", 0).coerceAtLeast(0),
                networkRecoveryEnabled = obj.optBoolean("networkRecoveryEnabled", true),
                lowMemoryPauseMb = obj.optInt("lowMemoryPauseMb", 450).coerceIn(128, 4096),
                targets = targetsMap
            )
        }.getOrDefault(RecoveryConfig())
    }

    fun saveRecoveryConfig(config: RecoveryConfig) {
        val obj = JSONObject().apply {
            put("masterEnabled", config.masterEnabled)
            put("autoJoinOnLaunch", config.autoJoinOnLaunch)
            put("autoJoinDelaySeconds", config.autoJoinDelaySeconds)
            put("ocrDisconnectEnabled", config.ocrDisconnectEnabled)
            put("unchangedScreenEnabled", config.unchangedScreenEnabled)
            put("unchangedScreenMinutes", config.unchangedScreenMinutes)
            put("preferLowPlayerPublicServers", config.preferLowPlayerPublicServers)
            put("sharedFallbackTarget", config.sharedFallbackTarget)
            put("scheduledRestartMinutes", config.scheduledRestartMinutes)
            put("networkRecoveryEnabled", config.networkRecoveryEnabled)
            put("lowMemoryPauseMb", config.lowMemoryPauseMb)
            val targetsObj = JSONObject()
            config.targets.forEach { (k, v) ->
                targetsObj.put(k, JSONObject().apply {
                    put("enabled", v.enabled)
                    put("target", v.targetUrlOrPlaceId)
                    put("private", v.isPrivateServer)
                })
            }
            put("targets", targetsObj)
        }
        prefs.edit().putString("recovery_config_json", obj.toString()).apply()
    }

    fun loadDiscordConfig(): DiscordAlertConfig {
        return DiscordAlertConfig(
            enabled = prefs.getBoolean("discord_enabled", false),
            webhookUrl = prefs.getString("discord_webhook_url", "") ?: "",
            deviceNickname = prefs.getString("discord_nickname", android.os.Build.MODEL ?: "Android")
                ?: (android.os.Build.MODEL ?: "Android"),
            reportIntervalMinutes = prefs.getInt("discord_report_interval", 15).coerceAtLeast(0),
            includeScreenshot = prefs.getBoolean("discord_include_screenshot", true),
            notifySession = prefs.getBoolean("discord_notify_session", true),
            notifyRecovery = prefs.getBoolean("discord_notify_recovery", true),
            notifyOcr = prefs.getBoolean("discord_notify_ocr", true),
            notifyErrors = prefs.getBoolean("discord_notify_errors", true)
        )
    }

    fun saveDiscordConfig(config: DiscordAlertConfig) {
        prefs.edit()
            .putBoolean("discord_enabled", config.enabled)
            .putString("discord_webhook_url", config.webhookUrl.trim())
            .putString("discord_nickname", config.deviceNickname.trim())
            .putInt("discord_report_interval", config.reportIntervalMinutes.coerceAtLeast(0))
            .putBoolean("discord_include_screenshot", config.includeScreenshot)
            .putBoolean("discord_notify_session", config.notifySession)
            .putBoolean("discord_notify_recovery", config.notifyRecovery)
            .putBoolean("discord_notify_ocr", config.notifyOcr)
            .putBoolean("discord_notify_errors", config.notifyErrors)
            .apply()
    }

    fun loadLogs(): List<ActivityLogEntry> {
        val raw = prefs.getString("activity_logs_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ActivityLogEntry(
                            id = o.optLong("id", i.toLong()),
                            timestampMs = o.optLong("ts", System.currentTimeMillis()),
                            instanceKey = o.optString("key", "system"),
                            instanceLabel = o.optString("label", "System"),
                            type = LogEventType.entries.find { it.name == o.optString("type") }
                                ?: LogEventType.SYSTEM,
                            message = o.optString("msg", ""),
                            isError = o.optBoolean("err", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveLogs(logs: List<ActivityLogEntry>) {
        val arr = JSONArray()
        logs.take(100).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("ts", e.timestampMs)
                put("key", e.instanceKey)
                put("label", e.instanceLabel)
                put("type", e.type.name)
                put("msg", e.message)
                put("err", e.isError)
            })
        }
        prefs.edit().putString("activity_logs_json", arr.toString()).apply()
    }

    fun loadCookies(): List<CookieSessionEntry> {
        val raw = prefs.getString("cookie_sessions_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CookieSessionEntry(
                            id = o.optString("id"),
                            accountLabel = o.optString("accountLabel"),
                            instanceKey = o.optString("instanceKey"),
                            cookiePreview = o.optString("cookiePreview"),
                            encryptedCookie = o.optString("encryptedCookie"),
                            savedAtMs = o.optLong("savedAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCookies(entries: List<CookieSessionEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("accountLabel", e.accountLabel)
                put("instanceKey", e.instanceKey)
                put("cookiePreview", e.cookiePreview)
                put("encryptedCookie", e.encryptedCookie)
                put("savedAtMs", e.savedAtMs)
            })
        }
        prefs.edit().putString("cookie_sessions_json", arr.toString()).apply()
    }
}
