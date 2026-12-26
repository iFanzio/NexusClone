package io.nexusclone.vault

import android.content.Context
import android.net.Uri
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.LogEventType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.niunaijun.blackbox.core.env.BEnvironment
import java.io.File

data class CloneFileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long
)

object CloneFileManager {
    fun getExternalRoot(userId: Int): File {
        return BEnvironment.getExternalUserDir(userId).apply { mkdirs() }
    }

    fun getExternalAppFilesDir(packageName: String, userId: Int): File {
        return BEnvironment.getExternalDataFilesDir(packageName, userId).apply { mkdirs() }
    }

    fun getInternalRoot(packageName: String, userId: Int): File {
        return BEnvironment.getDataDir(packageName, userId).apply { mkdirs() }
    }

    fun getDeltaAutoexecDir(userId: Int): File {
        val ext = getExternalRoot(userId)
        val candidates = listOf(
            File(ext, "Delta/Autoexecute"),
            File(ext, "Delta/autoexec"),
            File(ext, "Android/data/com.roblox.client/files/Delta/Autoexecute")
        )
        return candidates.firstOrNull { it.exists() } ?: File(ext, "Delta/Autoexecute").apply { mkdirs() }
    }

    fun getExecutorWorkspaceDir(userId: Int): File {
        val ext = getExternalRoot(userId)
        val candidates = listOf(
            File(ext, "Delta/Workspace"),
            File(ext, "Delta/workspace"),
            File(ext, "Android/data/com.roblox.client/files/Delta/Workspace")
        )
        return candidates.firstOrNull { it.exists() } ?: File(ext, "Delta/Workspace").apply { mkdirs() }
    }

    fun getExecutorConfigsDir(userId: Int): File {
        val ext = getExternalRoot(userId)
        val candidates = listOf(
            File(ext, "Delta/Configs"),
            File(ext, "Delta/configs"),
            File(ext, "Android/data/com.roblox.client/files/Delta/Configs")
        )
        return candidates.firstOrNull { it.exists() } ?: File(ext, "Delta/Configs").apply { mkdirs() }
    }

    fun listFiles(dir: File): List<CloneFileItem> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return (dir.listFiles() ?: emptyArray())
            .map {
                CloneFileItem(
                    name = it.name,
                    path = it.absolutePath,
                    isDirectory = it.isDirectory,
                    sizeBytes = if (it.isFile) it.length() else 0L,
                    lastModifiedMs = it.lastModified()
                )
            }
            .sortedWith(compareByDescending<CloneFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun readTextFile(path: String): Result<String> = runCatching {
        val f = File(path)
        if (!f.exists() || !f.isFile) error("File not found")
        if (f.length() > 512 * 1024) error("File too large to edit (>512 KB)")
        f.readText(Charsets.UTF_8)
    }

    fun writeTextFile(dir: File, fileName: String, content: String): Result<File> = runCatching {
        dir.mkdirs()
        val target = File(dir, fileName.trim())
        target.writeText(content, Charsets.UTF_8)
        ActivityLogStore.log(LogEventType.FILES, "Saved ${target.name} in ${dir.name}")
        target
    }

    fun createFolder(parent: File, name: String): Result<File> = runCatching {
        val target = File(parent, name.trim())
        if (!target.exists() && !target.mkdirs()) error("Could not create folder")
        target
    }

    fun deletePath(path: String): Boolean {
        val f = File(path)
        val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
        if (ok) ActivityLogStore.log(LogEventType.FILES, "Deleted ${f.name}")
        return ok
    }

    /**
     * Finds which other clones also have the exact same relative file (e.g. a shared autoexec script).
     */
    fun findMatchingClones(
        relativeSubPath: String,
        useExternal: Boolean,
        allClones: List<CloneInstance>
    ): List<CloneInstance> {
        return allClones.filter { inst ->
            val base = if (useExternal) getExternalRoot(inst.userId) else getInternalRoot(inst.packageName, inst.userId)
            File(base, relativeSubPath).exists()
        }
    }

    /**
     * Deletes a file from all specified clones (bulk delete for Autoexecute / Workspace scripts).
     */
    suspend fun deleteFileAcrossClones(
        relativeSubPath: String,
        useExternal: Boolean,
        targetClones: List<CloneInstance>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var removed = 0
            for (inst in targetClones) {
                val base = if (useExternal) getExternalRoot(inst.userId) else getInternalRoot(inst.packageName, inst.userId)
                val target = File(base, relativeSubPath)
                if (target.exists()) {
                    val ok = if (target.isDirectory) target.deleteRecursively() else target.delete()
                    if (ok) removed++
                }
            }
            ActivityLogStore.log(LogEventType.FILES, "Deleted $relativeSubPath from $removed clone(s)")
            removed
        }
    }

    suspend fun importUriToDir(context: Context, uri: Uri, destDir: File, fallbackName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                destDir.mkdirs()
                val name = resolveDisplayName(context, uri) ?: fallbackName
                val out = File(destDir, name)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    out.outputStream().use { output -> input.copyTo(output) }
                } ?: error("Cannot read selected file")
                ActivityLogStore.log(LogEventType.FILES, "Imported $name -> ${destDir.name}")
                out
            }
        }

    suspend fun copyFileToAllClones(
        sourceFile: File,
        relativeSubPath: String,
        useExternal: Boolean,
        allClones: List<CloneInstance>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            if (!sourceFile.exists() || !sourceFile.isFile) error("Source file not found")
            var copied = 0
            for (inst in allClones) {
                val base = if (useExternal) getExternalRoot(inst.userId) else getInternalRoot(inst.packageName, inst.userId)
                val dest = File(base, relativeSubPath)
                if (dest.canonicalPath == sourceFile.canonicalPath) continue
                dest.parentFile?.mkdirs()
                sourceFile.copyTo(dest, overwrite = true)
                copied++
            }
            ActivityLogStore.log(LogEventType.FILES, "Synced ${sourceFile.name} to $copied other clone(s)")
            copied
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull()
    }
}
