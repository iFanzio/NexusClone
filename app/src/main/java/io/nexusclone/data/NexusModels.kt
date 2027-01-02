package io.nexusclone.data

import android.graphics.Bitmap
import android.graphics.drawable.Drawable

enum class ControlsMode(val label: String) {
    NONE("Disconnected"),
    SHIZUKU("Shizuku"),
    WIRELESS_ADB("Wireless ADB"),
    ROOT("Root (su)")
}

enum class ThemeMode(val label: String) {
    DARK("Obsidian"),
    LIGHT("Paper"),
    OLED("Pure Black")
}

enum class ThemePalette(val label: String) {
    AXIOM("Axiom"),
    DEEP_SEA("Deep Sea"),
    HONEYCOMB("Honeycomb"),
    MOSS("Moss"),
    CHERRY_COLA("Cherry Cola"),
    FROST("Frost"),
    SORBET("Sorbet")
}

enum class SessionLightMode(val label: String, val defaultFps: Int) {
    DEFAULT("Default", 30),
    LIGHT("Light", 15),
    ULTRALIGHT("Ultralight", 10)
}

enum class RamTrimLevel(val label: String, val thresholdMb: Int) {
    OFF("Off", 0),
    BALANCED("Balanced (600 MB)", 600),
    AGGRESSIVE("Aggressive (420 MB)", 420),
    MAXIMUM("Maximum (280 MB)", 280)
}

enum class ScreenOrientationMode(val label: String) {
    AUTO("Auto"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class CpuLimitLevel(val label: String, val niceValue: Int, val fpsDivisor: Int) {
    OFF("Off", 0, 1),
    LOW("Low", 10, 2),
    STRICT("Strict", 19, 4)
}

enum class InstanceStatus(val label: String) {
    STARTING("Starting"),
    JOINING("Joining"),
    IN_GAME("In game"),
    TELEPORTING("Teleporting"),
    DISCONNECTED("Disconnected"),
    OFFLINE("No network"),
    LOCKED("Locked"),
    BANNED("Banned"),
    SIGNED_OUT("Signed out"),
    UPDATE_REQUIRED("Update Roblox")
}

enum class AccountHealthStatus(val label: String) {
    UNKNOWN("Unchecked"),
    ACTIVE("Active"),
    WARNED("Warned"),
    LOCKED("Locked"),
    BANNED("Banned"),
    SIGNED_OUT("Signed out")
}

enum class DisplayPreset(
    val label: String,
    val width: Int,
    val height: Int,
    val dpi: Int,
    val fps: Int
) {
    ULTRA_LOW("Ultra Low · 270×480", 270, 480, 120, 10),
    ECO("Eco · 360×640", 360, 640, 140, 10),
    BALANCED("Balanced · 480×854", 480, 854, 180, 10),
    SMOOTH("Smooth · 540×960", 540, 960, 200, 10),
    CRISP("Crisp · 720×1280", 720, 1280, 240, 10),
    CUSTOM("Custom Resolution", 480, 854, 180, 10)
}

data class CustomDisplayConfig(
    val width: Int = 480,
    val height: Int = 854,
    val dpi: Int = 180,
    val fps: Int = 10
)

data class ResolvedDisplaySpec(
    val width: Int,
    val height: Int,
    val dpi: Int,
    val fps: Int
)

data class AutoClickPoint(
    val x: Float,
    val y: Float,
    val label: String = ""
)

data class InstanceSettings(
    val cpuLimit: CpuLimitLevel = CpuLimitLevel.OFF,
    val muteAudio: Boolean = false,
    val lightMode: SessionLightMode = SessionLightMode.LIGHT,
    val headlessEnabled: Boolean = false,
    val headlessDelaySec: Int = 20,
    val ramTrimLevel: RamTrimLevel = RamTrimLevel.BALANCED,
    val fpsLimit: Int = 15,
    val fastFlagsEnabled: Boolean = true
)

enum class LogEventType(val label: String) {
    SESSION("Session"),
    RECOVERY("Recovery"),
    OCR("OCR"),
    CONTROLS("Controls"),
    BACKUP("Backup"),
    COOKIES("Cookies"),
    FILES("Files"),
    SYSTEM("System")
}

data class CloneInstance(
    val packageName: String,
    val userId: Int,
    val appName: String,
    val versionName: String,
    val icon: Drawable? = null,
    val isRunning: Boolean = false,
    val isRobloxVariant: Boolean = false,
    val customName: String = ""
) {
    val instanceKey: String get() = "$packageName#$userId"
    val displayLabel: String get() = customName.ifBlank { if (userId == 0) appName else "$appName #${userId + 1}" }
}

data class CloneProgressState(
    val title: String,
    val current: Int,
    val total: Int,
    val detail: String = ""
)

data class HostAppItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val sourceDir: String,
    val icon: Drawable? = null,
    val alreadyClonedCount: Int = 0
)

data class LiveSessionState(
    val instanceKey: String,
    val packageName: String,
    val userId: Int,
    val label: String,
    val displayId: Int,
    val isRunning: Boolean,
    val isLandscape: Boolean = false,
    val controlModeEnabled: Boolean = true,
    val preset: DisplayPreset = DisplayPreset.BALANCED,
    val spec: ResolvedDisplaySpec = ResolvedDisplaySpec(480, 854, 180, 10),
    val lastFrame: Bitmap? = null,
    val lastFrameHash: Long = 0L,
    val lastFrameChangeMs: Long = System.currentTimeMillis(),
    val startedAtMs: Long = System.currentTimeMillis(),
    val memoryMb: Int = 0,
    val statusText: String = "Live",
    val instanceStatus: InstanceStatus = InstanceStatus.IN_GAME,
    val lastOcrText: String = "",
    val autoClickEnabled: Boolean = false,
    val autoClickX: Float = 0.5f,
    val autoClickY: Float = 0.5f,
    val autoClickPoints: List<AutoClickPoint> = listOf(AutoClickPoint(0.5f, 0.5f, "Point 1")),
    val autoClickIntervalMs: Long = 1000L,
    val shareAutoClickAll: Boolean = false,
    val safeAutoTap: Boolean = true,
    val cpuLimit: CpuLimitLevel = CpuLimitLevel.OFF,
    val muteAudio: Boolean = false,
    val lightMode: SessionLightMode = SessionLightMode.LIGHT,
    val headlessEnabled: Boolean = false,
    val isHeadlessActive: Boolean = false,
    val ramTrimLevel: RamTrimLevel = RamTrimLevel.BALANCED,
    val fpsLimit: Int = 15,
    val fastFlagsEnabled: Boolean = true,
    val restartCount: Int = 0,
    val lastUserTouchMs: Long = 0L
)

data class SystemTelemetrySnapshot(
    val cpuPercent: Int = 0,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val usedRamGb: Float = 0f,
    val totalRamGb: Float = 4f,
    val ramPercent: Int = 0,
    val freeRamMb: Long = 0L,
    val uptimeMs: Long = 0L
)

data class RecoveryTarget(
    val instanceKey: String,
    val enabled: Boolean = false,
    val targetUrlOrPlaceId: String = "",
    val isPrivateServer: Boolean = false
)

data class RecoveryConfig(
    val masterEnabled: Boolean = false,
    val autoJoinOnLaunch: Boolean = true,
    val autoJoinDelaySeconds: Int = 8,
    val robloxLogDetectionEnabled: Boolean = true,
    val ocrDisconnectEnabled: Boolean = true,
    val unchangedScreenEnabled: Boolean = true,
    val unchangedScreenMinutes: Int = 5,
    val preferLowPlayerPublicServers: Boolean = false,
    val sharedFallbackTarget: String = "",
    val scheduledRestartMinutes: Int = 0,
    val networkRecoveryEnabled: Boolean = true,
    val lowMemoryPauseMb: Int = 450,
    val safeAutoTapEnabled: Boolean = true,
    val shareAutoClickPoints: Boolean = false,
    val sharedAutoClickPoints: List<AutoClickPoint> = listOf(AutoClickPoint(0.5f, 0.5f, "Point 1")),
    val sharedAutoClickIntervalMs: Long = 1000L,
    val targets: Map<String, RecoveryTarget> = emptyMap()
)

data class DiscordAlertConfig(
    val enabled: Boolean = false,
    val webhookUrl: String = "",
    val deviceNickname: String = android.os.Build.MODEL ?: "Android",
    val reportIntervalMinutes: Int = 15, // 0 = off, 5 / 10 / 15 / 30 / 60
    val includeScreenshot: Boolean = false,
    val notifySession: Boolean = false,
    val notifyRecovery: Boolean = false,
    val notifyOcr: Boolean = false,
    val notifyErrors: Boolean = true,
    val alertOnAccountIssue: Boolean = true,
    val alertOnDisconnect: Boolean = true,
    val spoilerAccountNames: Boolean = true
)

data class ActivityLogEntry(
    val id: Long = System.nanoTime(),
    val timestampMs: Long = System.currentTimeMillis(),
    val instanceKey: String = "system",
    val instanceLabel: String = "System",
    val type: LogEventType = LogEventType.SYSTEM,
    val message: String,
    val isError: Boolean = false
)

data class CookieSessionEntry(
    val id: String,
    val accountLabel: String,
    val instanceKey: String,
    val cookiePreview: String,
    val encryptedCookie: String,
    val savedAtMs: Long = System.currentTimeMillis(),
    val robloxUserId: Long = 0L,
    val healthStatus: AccountHealthStatus = AccountHealthStatus.UNKNOWN,
    val statusNote: String = "",
    val lastCheckedMs: Long = 0L
)

data class BackupArchiveInfo(
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val createdAtMs: Long,
    val encrypted: Boolean
)
