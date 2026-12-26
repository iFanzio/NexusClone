package io.nexusclone.engine

import android.app.ActivityManager
import android.content.Context
import io.nexusclone.data.SystemTelemetrySnapshot
import java.io.File

object SystemTelemetry {
    private val appStartMs = System.currentTimeMillis()
    private var lastTotalCpu = 0L
    private var lastIdleCpu = 0L
    private var lastCpuPct = 0

    fun sample(context: Context): SystemTelemetrySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mem)
        val totalBytes = mem.totalMem.coerceAtLeast(1L)
        val availBytes = mem.availMem.coerceAtLeast(0L)
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
        val totalGb = totalBytes / (1024f * 1024f * 1024f)
        val usedGb = usedBytes / (1024f * 1024f * 1024f)
        val ramPct = ((usedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)

        return SystemTelemetrySnapshot(
            cpuPercent = sampleCpuPercent(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            usedRamGb = usedGb,
            totalRamGb = totalGb,
            ramPercent = ramPct,
            freeRamMb = availBytes / (1024L * 1024L),
            uptimeMs = System.currentTimeMillis() - appStartMs
        )
    }

    /**
     * Estimates RAM (PSS in MB) used by virtual clone processes (:p0..:p49).
     */
    fun sampleCloneRamMb(context: Context, userId: Int): Int {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0
            val procs = am.runningAppProcesses ?: return 0
            val slotSuffix = ":p$userId"
            val matched = procs.firstOrNull { it.processName.endsWith(slotSuffix) }
                ?: procs.firstOrNull { it.processName.contains(":p") }
                ?: return 0
            val memInfos = am.getProcessMemoryInfo(intArrayOf(matched.pid))
            val totalPssKb = memInfos.firstOrNull()?.totalPss ?: 0
            (totalPssKb / 1024).coerceAtLeast(0)
        }.getOrDefault(0)
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return when {
            h > 0 -> "${h}h ${m}m"
            m > 0 -> "${m}m ${s}s"
            else -> "${s}s"
        }
    }

    private fun sampleCpuPercent(): Int {
        return runCatching {
            val line = File("/proc/stat").useLines { it.firstOrNull() } ?: return lastCpuPct
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size < 5) return lastCpuPct
            val user = parts[1].toLongOrNull() ?: 0L
            val nice = parts[2].toLongOrNull() ?: 0L
            val system = parts[3].toLongOrNull() ?: 0L
            val idle = parts[4].toLongOrNull() ?: 0L
            val iowait = parts.getOrNull(5)?.toLongOrNull() ?: 0L
            val irq = parts.getOrNull(6)?.toLongOrNull() ?: 0L
            val softirq = parts.getOrNull(7)?.toLongOrNull() ?: 0L
            val total = user + nice + system + idle + iowait + irq + softirq
            val dTotal = total - lastTotalCpu
            val dIdle = idle - lastIdleCpu
            lastTotalCpu = total
            lastIdleCpu = idle
            if (dTotal > 0L) {
                lastCpuPct = (((dTotal - dIdle) * 100L) / dTotal).toInt().coerceIn(0, 100)
            }
            lastCpuPct
        }.getOrDefault(lastCpuPct)
    }
}
