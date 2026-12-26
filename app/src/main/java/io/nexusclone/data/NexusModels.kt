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
    LIGHT("Light"),
    DARK("Dark"),
    OLED("Pure Black")
}

enum class ThemePalette(val label: String) {
    FISHY_SLATE("Fishy Slate"),
    MIDNIGHT_INDIGO("Midnight Indigo"),
    CATPPUCCIN("Catppuccin"),
    EMERALD_FROST("Emerald Frost"),
    CRIMSON_OBSIDIAN("Crimson")
}

enum class DisplayPreset(
    val label: String,
    val width: Int,
    val height: Int,
    val dpi: Int,
    val fps: Int
) {
    ULTRA_LOW("Ultra Low 270p · 3 FPS", 270, 480, 120, 3),
    ECO("Eco 360p · 5 FPS", 360, 640, 140, 5),
    BALANCED("Balanced 480p · 10 FPS", 480, 854, 180, 10),
    SMOOTH("Smooth 540p · 15 FPS", 540, 960, 200, 15),
    CRISP("Crisp 720p · 20 FPS", 720, 1280, 240, 20),
    CUSTOM("Custom", 480, 854, 180, 10)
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
    val isRobloxVariant: Boolean = false
) {
    val instanceKey: String get() = "$packageName#$userId"
    val displayLabel: String get() = if (userId == 0) appName else "$appName #${userId + 1}"
}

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
    val lastOcrText: String = "",
    val autoClickEnabled: Boolean = false,
    val autoClickX: Float = 0.5f,
    val autoClickY: Float = 0.5f,
    val autoClickIntervalMs: Long = 1000L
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
    val ocrDisconnectEnabled: Boolean = true,
    val unchangedScreenEnabled: Boolean = true,
    val unchangedScreenMinutes: Int = 5,
    val preferLowPlayerPublicServers: Boolean = false,
    val sharedFallbackTarget: String = "",
    val scheduledRestartMinutes: Int = 0,
    val networkRecoveryEnabled: Boolean = true,
    val lowMemoryPauseMb: Int = 450,
    val targets: Map<String, RecoveryTarget> = emptyMap()
)

data class DiscordAlertConfig(
    val enabled: Boolean = false,
    val webhookUrl: String = "",
    val deviceNickname: String = android.os.Build.MODEL ?: "Android",
    val reportIntervalMinutes: Int = 15, // 0 = off, 5 / 10 / 15 / 30 / 60
    val includeScreenshot: Boolean = true,
    val notifySession: Boolean = true,
    val notifyRecovery: Boolean = true,
    val notifyOcr: Boolean = true,
    val notifyErrors: Boolean = true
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
    val savedAtMs: Long = System.currentTimeMillis()
)

data class BackupArchiveInfo(
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val createdAtMs: Long,
    val encrypted: Boolean
)
