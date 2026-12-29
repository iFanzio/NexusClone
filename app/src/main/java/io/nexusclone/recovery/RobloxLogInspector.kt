package io.nexusclone.recovery

import io.nexusclone.data.InstanceStatus
import io.nexusclone.vault.CloneFileManager
import java.io.File
import java.io.RandomAccessFile

data class RobloxLogState(
    val status: InstanceStatus,
    val reason: String = ""
)

/**
 * Lightweight tail-reader for Roblox's internal log files inside each clone's sandbox.
 * Distinguishes real disconnects/kicks/errors from teleports and executor script prints.
 */
object RobloxLogInspector {
    private const val TAIL_BYTES = 16_384L

    fun inspectCloneLog(packageName: String, userId: Int, minModifiedMs: Long = 0L): RobloxLogState? {
        val logFile = findLatestRobloxLog(packageName, userId, minModifiedMs) ?: return null
        val tail = readTail(logFile, TAIL_BYTES)
        if (tail.isBlank()) return null

        val lines = tail.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            // Ignore script/executor print lines so they never cause false disconnects
            .filterNot { line ->
                line.contains("[Output]", ignoreCase = true) ||
                    line.contains("Script '", ignoreCase = true) ||
                    line.contains("LocalScript", ignoreCase = true)
            }
            .toList()

        // Scan from newest line backwards for the most recent decisive event
        for (line in lines.asReversed()) {
            val lower = line.lowercase()

            if (lower.contains("version of roblox may be out of date") ||
                lower.contains("client version is out of date") ||
                lower.contains("upgrade required")
            ) {
                return RobloxLogState(InstanceStatus.UPDATE_REQUIRED, "Roblox requires an update")
            }

            if (lower.contains("account is locked") || lower.contains("security lock")) {
                return RobloxLogState(InstanceStatus.LOCKED, "Roblox account locked")
            }

            if (lower.contains("user is banned") || lower.contains("account has been moderated")) {
                return RobloxLogState(InstanceStatus.BANNED, "Roblox account moderated/banned")
            }

            if (lower.contains("errorcode: 267") || lower.contains("you have been kicked")) {
                return RobloxLogState(InstanceStatus.DISCONNECTED, "Kicked from server (Error 267)")
            }

            if (lower.contains("errorcode: 279") || lower.contains("failed to connect to the game")) {
                return RobloxLogState(InstanceStatus.DISCONNECTED, "Connection failed (Error 279)")
            }

            if (lower.contains("errorcode: 277") ||
                lower.contains("errorcode: 256") ||
                lower.contains("lost connection to the game server") ||
                lower.contains("disconnected from game") ||
                lower.contains("connection lost")
            ) {
                return RobloxLogState(InstanceStatus.DISCONNECTED, "Disconnected from server")
            }

            if (lower.contains("teleportservice") ||
                lower.contains("requesting teleport") ||
                lower.contains("teleporting to place") ||
                lower.contains("startteleport")
            ) {
                return RobloxLogState(InstanceStatus.TELEPORTING, "Teleporting between places")
            }

            if (lower.contains("connection accepted from") ||
                lower.contains("successfully joined") ||
                lower.contains("reportgamelaunch") ||
                lower.contains("joinscripturl") ||
                (lower.contains("rakpeer") && lower.contains("connected")) ||
                (lower.contains("networkclient") && lower.contains("connected"))
            ) {
                return RobloxLogState(InstanceStatus.IN_GAME, "In game")
            }
        }
        return null
    }

    private fun findLatestRobloxLog(packageName: String, userId: Int, minModifiedMs: Long = 0L): File? {
        val internal = CloneFileManager.getInternalRoot(packageName, userId)
        val extApp = CloneFileManager.getExternalAppFilesDir(packageName, userId)
        val candidateDirs = listOf(
            File(internal, "files/logs"),
            File(internal, "cache/logs"),
            File(extApp, "logs"),
            File(extApp, "Roblox/logs")
        )
        return candidateDirs
            .filter { it.exists() && it.isDirectory }
            .flatMap { dir -> (dir.listFiles() ?: emptyArray()).toList() }
            .filter {
                it.isFile &&
                    (it.name.endsWith(".log", true) || it.name.endsWith(".txt", true)) &&
                    (minModifiedMs <= 0L || it.lastModified() >= minModifiedMs)
            }
            .maxByOrNull { it.lastModified() }
    }

    private fun readTail(file: File, maxBytes: Long): String {
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val len = raf.length()
                val start = (len - maxBytes).coerceAtLeast(0L)
                raf.seek(start)
                val buf = ByteArray((len - start).toInt())
                raf.readFully(buf)
                String(buf, Charsets.UTF_8)
            }
        }.getOrDefault("")
    }
}
