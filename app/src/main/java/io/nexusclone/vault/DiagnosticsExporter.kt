package io.nexusclone.vault

import android.content.Context
import android.os.Build
import io.nexusclone.controls.ControlsBridge
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.NexusPrefs
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.CloneEngineManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticsExporter {
    fun buildReport(context: Context, cloneCount: Int): String {
        val prefs = NexusPrefs(context)
        val rec = prefs.loadRecoveryConfig()
        val disc = prefs.loadDiscordConfig()
        val sessions = LiveDisplayManager.sessions.value
        val freeMb = CloneEngineManager.getFreeMemoryMb(context)
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

        return buildString {
            appendLine("=== NexusClone Diagnostics Report ===")
            appendLine("Generated: ${fmt.format(Date())}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT}, Android ${Build.VERSION.RELEASE})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("Free RAM: ${freeMb} MB")
            appendLine("Controls Bridge: ${ControlsBridge.activeMode.value.label} (${ControlsBridge.statusDetail.value})")
            appendLine("Default Display Preset: ${prefs.defaultDisplayPreset.label}")
            appendLine("Foreground Fallback: ${prefs.preferForegroundFallback}")
            appendLine("Cloned Instances: $cloneCount")
            appendLine("Active Live Sessions: ${sessions.size}")
            sessions.values.forEach { s ->
                appendLine("  - ${s.label} [${s.packageName}#${s.userId}] Display=${s.displayId} Status=${s.statusText}")
            }
            appendLine("Auto Recovery: enabled=${rec.masterEnabled}, ocr=${rec.ocrDisconnectEnabled}, stall=${rec.unchangedScreenEnabled} (${rec.unchangedScreenMinutes}m), lowPlayer=${rec.preferLowPlayerPublicServers}")
            appendLine("Discord Alerts: enabled=${disc.enabled}, webhookConfigured=${disc.webhookUrl.isNotBlank()}, nickname=${disc.deviceNickname}")
            appendLine()
            appendLine("=== Recent Activity Logs (last 25) ===")
            ActivityLogStore.logs.value.take(25).forEach { e ->
                appendLine("[${fmt.format(Date(e.timestampMs))}] [${e.type.label}] (${e.instanceLabel}) ${e.message}")
            }
        }
    }
}
