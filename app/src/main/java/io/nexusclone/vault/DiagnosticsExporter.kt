package io.nexusclone.vault

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import io.nexusclone.controls.ControlsBridge
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.NexusPrefs
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.CloneEngineManager
import java.io.File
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
            appendLine("Default Display Preset: ${prefs.defaultDisplayPreset.label} @ ${prefs.liveDisplayFps} FPS")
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

    /**
     * Captures a fresh logcat snapshot to Downloads/logs/io.nexusclone.app_logcat.txt
     * and deletes any older/previous logcat files first so they never pile up.
     */
    fun exportLogcatReplacingOld(context: Context): Result<String> = runCatching {
        val prefix = "${context.packageName}_logcat"
        val fileName = "${prefix}.txt"
        val dump = runCatching {
            val proc = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-v", "threadtime", "-t", "2500"))
            proc.inputStream.bufferedReader().use { it.readText() }
        }.getOrElse { "Failed to read logcat: ${it.message}\n" }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            // Delete any previous logcat files matching prefix
            runCatching {
                resolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${MediaStore.Downloads.DISPLAY_NAME} LIKE ?",
                    arrayOf("$prefix%")
                )
            }
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/logs")
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create logcat file in Downloads/logs")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(dump.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Could not write logcat output stream")
            "Downloads/logs/$fileName"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "logs")
            if (!dir.exists()) dir.mkdirs()
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.name.startsWith(prefix)) f.delete()
            }
            val outFile = File(dir, fileName)
            outFile.writeText(dump, Charsets.UTF_8)
            outFile.absolutePath
        }
    }
}
