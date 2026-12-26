package io.nexusclone.vault

import android.content.Context
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.BackupArchiveInfo
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.LogEventType
import io.nexusclone.data.NexusPrefs
import io.nexusclone.engine.CloneEngineManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object CloneBackupManager {
    private fun getBackupDir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "NexusCloneBackups").apply { mkdirs() }
    }

    fun listBackups(context: Context): List<BackupArchiveInfo> {
        val dir = getBackupDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".zip") || it.name.endsWith(".nxbak")) }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                BackupArchiveInfo(
                    fileName = it.name,
                    filePath = it.absolutePath,
                    sizeBytes = it.length(),
                    createdAtMs = it.lastModified(),
                    encrypted = it.name.endsWith(".nxbak")
                )
            } ?: emptyList()
    }

    suspend fun createBackup(
        context: Context,
        selectedInstances: List<CloneInstance>
    ): Result<BackupArchiveInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(getBackupDir(context), "nexus_backup_$stamp.zip")
            val manifest = JSONObject().apply {
                put("version", 1)
                put("createdAt", System.currentTimeMillis())
                val arr = JSONArray()
                selectedInstances.forEach { inst ->
                    arr.put(JSONObject().apply {
                        put("packageName", inst.packageName)
                        put("userId", inst.userId)
                        put("appName", inst.appName)
                    })
                }
                put("clones", arr)
                put("recoveryConfig", NexusPrefs(context).loadRecoveryConfig().sharedFallbackTarget)
            }

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                for (inst in selectedInstances) {
                    CloneEngineManager.stopInstance(inst.packageName, inst.userId)
                    val dataDir = CloneEngineManager.getVirtualDataDir(inst.packageName, inst.userId)
                    if (dataDir.exists()) {
                        val prefix = "data/${inst.packageName}_${inst.userId}/"
                        zipDirectory(dataDir, prefix, zos)
                    }
                }
            }

            val info = BackupArchiveInfo(
                fileName = outFile.name,
                filePath = outFile.absolutePath,
                sizeBytes = outFile.length(),
                createdAtMs = outFile.lastModified(),
                encrypted = false
            )
            ActivityLogStore.log(
                LogEventType.BACKUP,
                "Exported ${selectedInstances.size} clone(s) to ${outFile.name} (${outFile.length() / 1024} KB)"
            )
            info
        }
    }

    suspend fun restoreBackup(context: Context, archivePath: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(archivePath)
            if (!file.exists()) error("Backup file not found")
            var restoredClones = 0
            val clonesList = mutableListOf<Pair<String, Int>>()

            ZipInputStream(BufferedInputStream(FileInputStream(file))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "manifest.json") {
                        val json = JSONObject(zis.readBytes().toString(Charsets.UTF_8))
                        val arr = json.optJSONArray("clones")
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val o = arr.getJSONObject(i)
                                clonesList.add(o.getString("packageName") to o.getInt("userId"))
                            }
                        }
                    } else if (entry.name.startsWith("data/") && !entry.isDirectory) {
                        val parts = entry.name.removePrefix("data/").split("/", limit = 2)
                        if (parts.size == 2) {
                            val folder = parts[0]
                            val relPath = parts[1]
                            val sepIdx = folder.lastIndexOf('_')
                            if (sepIdx > 0) {
                                val pkg = folder.substring(0, sepIdx)
                                val uid = folder.substring(sepIdx + 1).toIntOrNull() ?: 0
                                val targetBase = CloneEngineManager.getVirtualDataDir(pkg, uid)
                                val outTarget = File(targetBase, relPath)
                                if (outTarget.canonicalPath.startsWith(targetBase.canonicalPath)) {
                                    outTarget.parentFile?.mkdirs()
                                    FileOutputStream(outTarget).use { fos -> zis.copyTo(fos) }
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            restoredClones = clonesList.size
            ActivityLogStore.log(
                LogEventType.BACKUP,
                "Restored $restoredClones clone(s) from ${file.name}"
            )
            restoredClones
        }
    }

    fun deleteBackup(archivePath: String): Boolean {
        val ok = File(archivePath).delete()
        if (ok) ActivityLogStore.log(LogEventType.BACKUP, "Deleted backup archive")
        return ok
    }

    private fun zipDirectory(dir: File, prefix: String, zos: ZipOutputStream) {
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.name == "cache" || f.name == "code_cache") continue
            if (f.isDirectory) {
                zipDirectory(f, "$prefix${f.name}/", zos)
            } else if (f.isFile && f.canRead()) {
                runCatching {
                    zos.putNextEntry(ZipEntry("$prefix${f.name}"))
                    FileInputStream(f).use { fis -> fis.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
    }
}
