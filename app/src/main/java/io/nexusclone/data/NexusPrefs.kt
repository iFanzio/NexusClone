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

    var liveDisplayFps: Int
        get() = prefs.getInt("live_display_fps", 10).coerceIn(1, 60)
        set(value) = prefs.edit().putInt("live_display_fps", value.coerceIn(1, 60)).apply()

    var customDisplayConfig: CustomDisplayConfig
        get() = CustomDisplayConfig(
            width = prefs.getInt("custom_disp_w", 480).coerceIn(240, 1440),
            height = prefs.getInt("custom_disp_h", 854).coerceIn(320, 2560),
            dpi = prefs.getInt("custom_disp_dpi", 180).coerceIn(100, 480),
            fps = liveDisplayFps
        )
        set(v) = prefs.edit()
            .putInt("custom_disp_w", v.width.coerceIn(240, 1440))
            .putInt("custom_disp_h", v.height.coerceIn(320, 2560))
            .putInt("custom_disp_dpi", v.dpi.coerceIn(100, 480))
            .apply()

    fun resolveDisplaySpec(preset: DisplayPreset = defaultDisplayPreset): ResolvedDisplaySpec {
        val fps = if (performanceMode) minOf(liveDisplayFps, 2) else liveDisplayFps
        return if (preset == DisplayPreset.CUSTOM) {
            val c = customDisplayConfig
            ResolvedDisplaySpec(c.width, c.height, c.dpi, fps)
        } else {
            ResolvedDisplaySpec(preset.width, preset.height, preset.dpi, fps)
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
            ?: ThemeMode.DARK
        set(value) = prefs.edit().putString("theme_mode", value.name).apply()

    var themePalette: ThemePalette
        get() = ThemePalette.entries.find { it.name == prefs.getString("theme_palette", null) }
            ?: ThemePalette.AXIOM
        set(value) = prefs.edit().putString("theme_palette", value.name).apply()

    var defaultLightMode: SessionLightMode
        get() = SessionLightMode.entries.find { it.name == prefs.getString("default_light_mode", null) }
            ?: SessionLightMode.LIGHT
        set(value) = prefs.edit().putString("default_light_mode", value.name).apply()

    var globalHeadlessEnabled: Boolean
        get() = prefs.getBoolean("global_headless_enabled", false)
        set(value) = prefs.edit().putBoolean("global_headless_enabled", value).apply()

    var globalRamTrimLevel: RamTrimLevel
        get() = RamTrimLevel.entries.find { it.name == prefs.getString("global_ram_trim", null) }
            ?: RamTrimLevel.BALANCED
        set(value) = prefs.edit().putString("global_ram_trim", value.name).apply()

    var performanceMode: Boolean
        get() = prefs.getBoolean("performance_mode", false)
        set(value) = prefs.edit().putBoolean("performance_mode", value).apply()

    var startAfterReboot: Boolean
        get() = prefs.getBoolean("start_after_reboot", false)
        set(value) = prefs.edit().putBoolean("start_after_reboot", value).apply()

    var remoteServerEnabled: Boolean
        get() = prefs.getBoolean("remote_server_enabled", false)
        set(value) = prefs.edit().putBoolean("remote_server_enabled", value).apply()

    var remoteServerPort: Int
        get() = prefs.getInt("remote_server_port", 8765).coerceIn(1024, 65535)
        set(value) = prefs.edit().putInt("remote_server_port", value.coerceIn(1024, 65535)).apply()

    var hideUsernames: Boolean
        get() = prefs.getBoolean("hide_usernames", false)
        set(value) = prefs.edit().putBoolean("hide_usernames", value).apply()

    fun getCustomCloneName(instanceKey: String): String {
        val raw = prefs.getString("custom_clone_names_json", null) ?: return ""
        return runCatching { JSONObject(raw).optString(instanceKey, "") }.getOrDefault("")
    }

    fun setCustomCloneName(instanceKey: String, name: String) {
        val root = runCatching {
            JSONObject(prefs.getString("custom_clone_names_json", "{}") ?: "{}")
        }.getOrDefault(JSONObject())
        val trimmed = name.trim()
        if (trimmed.isEmpty()) root.remove(instanceKey) else root.put(instanceKey, trimmed)
        prefs.edit().putString("custom_clone_names_json", root.toString()).apply()
    }

    var screenOrientationMode: ScreenOrientationMode
        get() = ScreenOrientationMode.entries.find { it.name == prefs.getString("screen_orientation_mode", null) }
            ?: ScreenOrientationMode.AUTO
        set(value) = prefs.edit().putString("screen_orientation_mode", value.name).apply()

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

    fun loadInstanceSettings(instanceKey: String): InstanceSettings {
        val raw = prefs.getString("instance_settings_json", null)
        val defaultSettings = InstanceSettings(
            lightMode = defaultLightMode,
            headlessEnabled = globalHeadlessEnabled,
            ramTrimLevel = globalRamTrimLevel,
            fpsLimit = defaultLightMode.defaultFps,
            fastFlagsEnabled = defaultLightMode != SessionLightMode.DEFAULT
        )
        if (raw == null) return defaultSettings
        return runCatching {
            val obj = JSONObject(raw).optJSONObject(instanceKey) ?: return defaultSettings
            InstanceSettings(
                cpuLimit = CpuLimitLevel.entries.find { it.name == obj.optString("cpuLimit") }
                    ?: CpuLimitLevel.OFF,
                muteAudio = obj.optBoolean("muteAudio", false),
                lightMode = SessionLightMode.entries.find { it.name == obj.optString("lightMode") }
                    ?: defaultLightMode,
                headlessEnabled = obj.optBoolean("headlessEnabled", globalHeadlessEnabled),
                headlessDelaySec = obj.optInt("headlessDelaySec", 20).coerceIn(5, 180),
                ramTrimLevel = RamTrimLevel.entries.find { it.name == obj.optString("ramTrimLevel") }
                    ?: globalRamTrimLevel,
                fpsLimit = obj.optInt("fpsLimit", defaultLightMode.defaultFps).coerceIn(5, 60),
                fastFlagsEnabled = obj.optBoolean("fastFlagsEnabled", true)
            )
        }.getOrDefault(defaultSettings)
    }

    fun saveInstanceSettings(instanceKey: String, settings: InstanceSettings) {
        val root = runCatching {
            JSONObject(prefs.getString("instance_settings_json", "{}") ?: "{}")
        }.getOrDefault(JSONObject())
        root.put(instanceKey, JSONObject().apply {
            put("cpuLimit", settings.cpuLimit.name)
            put("muteAudio", settings.muteAudio)
            put("lightMode", settings.lightMode.name)
            put("headlessEnabled", settings.headlessEnabled)
            put("headlessDelaySec", settings.headlessDelaySec)
            put("ramTrimLevel", settings.ramTrimLevel.name)
            put("fpsLimit", settings.fpsLimit)
            put("fastFlagsEnabled", settings.fastFlagsEnabled)
        })
        prefs.edit().putString("instance_settings_json", root.toString()).apply()
    }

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
            val sharedPoints = buildList {
                val arr = obj.optJSONArray("sharedAutoClickPoints")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val p = arr.getJSONObject(i)
                        add(
                            AutoClickPoint(
                                x = p.optDouble("x", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                                y = p.optDouble("y", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                                label = p.optString("label", "Point ${i + 1}")
                            )
                        )
                    }
                }
            }.ifEmpty { listOf(AutoClickPoint(0.5f, 0.5f, "Point 1")) }

            RecoveryConfig(
                masterEnabled = obj.optBoolean("masterEnabled", false),
                autoJoinOnLaunch = obj.optBoolean("autoJoinOnLaunch", true),
                autoJoinDelaySeconds = obj.optInt("autoJoinDelaySeconds", 8).coerceIn(2, 30),
                robloxLogDetectionEnabled = obj.optBoolean("robloxLogDetectionEnabled", true),
                ocrDisconnectEnabled = obj.optBoolean("ocrDisconnectEnabled", true),
                unchangedScreenEnabled = obj.optBoolean("unchangedScreenEnabled", true),
                unchangedScreenMinutes = obj.optInt("unchangedScreenMinutes", 5).coerceIn(1, 60),
                preferLowPlayerPublicServers = obj.optBoolean("preferLowPlayerPublicServers", false),
                sharedFallbackTarget = obj.optString("sharedFallbackTarget", ""),
                scheduledRestartMinutes = obj.optInt("scheduledRestartMinutes", 0).coerceAtLeast(0),
                networkRecoveryEnabled = obj.optBoolean("networkRecoveryEnabled", true),
                lowMemoryPauseMb = obj.optInt("lowMemoryPauseMb", 450).coerceIn(128, 4096),
                safeAutoTapEnabled = obj.optBoolean("safeAutoTapEnabled", true),
                shareAutoClickPoints = obj.optBoolean("shareAutoClickPoints", false),
                sharedAutoClickPoints = sharedPoints,
                sharedAutoClickIntervalMs = obj.optLong("sharedAutoClickIntervalMs", 1000L).coerceIn(100L, 600_000L),
                targets = targetsMap
            )
        }.getOrDefault(RecoveryConfig())
    }

    fun saveRecoveryConfig(config: RecoveryConfig) {
        val obj = JSONObject().apply {
            put("masterEnabled", config.masterEnabled)
            put("autoJoinOnLaunch", config.autoJoinOnLaunch)
            put("autoJoinDelaySeconds", config.autoJoinDelaySeconds)
            put("robloxLogDetectionEnabled", config.robloxLogDetectionEnabled)
            put("ocrDisconnectEnabled", config.ocrDisconnectEnabled)
            put("unchangedScreenEnabled", config.unchangedScreenEnabled)
            put("unchangedScreenMinutes", config.unchangedScreenMinutes)
            put("preferLowPlayerPublicServers", config.preferLowPlayerPublicServers)
            put("sharedFallbackTarget", config.sharedFallbackTarget)
            put("scheduledRestartMinutes", config.scheduledRestartMinutes)
            put("networkRecoveryEnabled", config.networkRecoveryEnabled)
            put("lowMemoryPauseMb", config.lowMemoryPauseMb)
            put("safeAutoTapEnabled", config.safeAutoTapEnabled)
            put("shareAutoClickPoints", config.shareAutoClickPoints)
            put("sharedAutoClickIntervalMs", config.sharedAutoClickIntervalMs)
            val ptsArr = JSONArray()
            config.sharedAutoClickPoints.forEach { p ->
                ptsArr.put(JSONObject().apply {
                    put("x", p.x.toDouble())
                    put("y", p.y.toDouble())
                    put("label", p.label)
                })
            }
            put("sharedAutoClickPoints", ptsArr)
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
            includeScreenshot = false,
            notifySession = false,
            notifyRecovery = false,
            notifyOcr = false,
            notifyErrors = prefs.getBoolean("discord_notify_errors", true),
            alertOnAccountIssue = prefs.getBoolean("discord_alert_account", true),
            alertOnDisconnect = prefs.getBoolean("discord_alert_disconnect", true),
            spoilerAccountNames = prefs.getBoolean("discord_spoiler_names", true)
        )
    }

    fun saveDiscordConfig(config: DiscordAlertConfig) {
        prefs.edit()
            .putBoolean("discord_enabled", config.enabled)
            .putString("discord_webhook_url", config.webhookUrl.trim())
            .putString("discord_nickname", config.deviceNickname.trim())
            .putInt("discord_report_interval", config.reportIntervalMinutes.coerceAtLeast(0))
            .putBoolean("discord_include_screenshot", false)
            .putBoolean("discord_notify_errors", config.notifyErrors)
            .putBoolean("discord_alert_account", config.alertOnAccountIssue)
            .putBoolean("discord_alert_disconnect", config.alertOnDisconnect)
            .putBoolean("discord_spoiler_names", config.spoilerAccountNames)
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
                            id = o.getString("id"),
                            accountLabel = o.optString("label", "Roblox Account"),
                            instanceKey = o.optString("key", ""),
                            cookiePreview = o.optString("preview", "***"),
                            encryptedCookie = o.getString("enc"),
                            savedAtMs = o.optLong("ts", System.currentTimeMillis()),
                            robloxUserId = o.optLong("uid", 0L),
                            healthStatus = AccountHealthStatus.entries.find { it.name == o.optString("health") }
                                ?: AccountHealthStatus.UNKNOWN,
                            statusNote = o.optString("note", ""),
                            lastCheckedMs = o.optLong("checked", 0L)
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
                put("label", e.accountLabel)
                put("key", e.instanceKey)
                put("preview", e.cookiePreview)
                put("enc", e.encryptedCookie)
                put("ts", e.savedAtMs)
                put("uid", e.robloxUserId)
                put("health", e.healthStatus.name)
                put("note", e.statusNote)
                put("checked", e.lastCheckedMs)
            })
        }
        prefs.edit().putString("cookie_sessions_json", arr.toString()).apply()
    }
}
