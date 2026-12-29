package io.nexusclone.engine

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.HostAppItem
import io.nexusclone.data.LogEventType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.core.GmsCore
import top.niunaijun.blackbox.core.env.BEnvironment
import java.io.File

object CloneEngineManager {
    val ROBLOX_PACKAGES = setOf(
        "com.roblox.client",
        "free.noka9",
        "com.asahi.clienb"
    )

    fun isRobloxPackage(packageName: String): Boolean =
        ROBLOX_PACKAGES.contains(packageName) || packageName.contains("roblox", ignoreCase = true)

    suspend fun getClonedInstances(context: Context): List<CloneInstance> = withContext(Dispatchers.IO) {
        val core = BlackBoxCore.get()
        val pm = context.packageManager
        val users = runCatching { core.users }.getOrDefault(emptyList())
        val userIds = if (users.isEmpty()) listOf(0) else users.map { it.id }.distinct().sorted()
        val result = mutableListOf<CloneInstance>()

        val seen = HashSet<String>()
        for (uid in userIds) {
            // Use getInstalledPackagesAsUser so only packages truly installed in this slot are returned
            val installedRefs = runCatching {
                BlackBoxCore.getBPackageManager().getInstalledPackagesAsUser(uid)
            }.getOrDefault(emptyList())

            for (ref in installedRefs) {
                val pkg = ref.packageName ?: continue
                if (pkg == context.packageName) continue
                if (isHiddenSystemOrGooglePackage(pkg)) continue
                val key = "$pkg#$uid"
                if (!seen.add(key)) continue
                val pi = runCatching {
                    BlackBoxCore.getBPackageManager().getPackageInfo(pkg, PackageManager.GET_META_DATA, uid)
                }.getOrNull() ?: continue
                val appInfo = pi.applicationInfo
                val label = runCatching {
                    appInfo?.loadLabel(pm)?.toString()
                }.getOrNull() ?: pkg
                val icon = runCatching { appInfo?.loadIcon(pm) }.getOrNull()
                result.add(
                    CloneInstance(
                        packageName = pkg,
                        userId = uid,
                        appName = label,
                        versionName = pi.versionName ?: "1.0",
                        icon = icon,
                        isRunning = isInstanceRunning(context, pkg),
                        isRobloxVariant = isRobloxPackage(pkg)
                    )
                )
            }
        }
        result.sortedWith(compareBy<CloneInstance>({ it.appName.lowercase() }, { it.userId }))
    }

    private fun isHiddenSystemOrGooglePackage(pkg: String): Boolean {
        if (GmsCore.isGoogleAppOrService(pkg)) return true
        val lower = pkg.lowercase()
        return lower.startsWith("com.google.android.") ||
            lower == "com.android.vending" ||
            lower == "android" ||
            lower == "com.android.webview"
    }

    suspend fun getHostApps(context: Context): List<HostAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val existingCounts = getClonedInstances(context).groupingBy { it.packageName }.eachCount()
        val installed = pm.getInstalledPackages(0)
        installed.mapNotNull { pi ->
            val ai = pi.applicationInfo ?: return@mapNotNull null
            if (pi.packageName == context.packageName) return@mapNotNull null
            // Include user apps and launchable system apps
            val isUserApp = (ai.flags and ApplicationInfo.FLAG_SYSTEM) == 0
            val launchable = pm.getLaunchIntentForPackage(pi.packageName) != null
            if (!isUserApp && !launchable) return@mapNotNull null
            HostAppItem(
                packageName = pi.packageName,
                appName = runCatching { ai.loadLabel(pm).toString() }.getOrDefault(pi.packageName),
                versionName = pi.versionName ?: "1.0",
                sourceDir = ai.sourceDir ?: "",
                icon = runCatching { ai.loadIcon(pm) }.getOrNull(),
                alreadyClonedCount = existingCounts[pi.packageName] ?: 0
            )
        }.sortedWith(
            compareByDescending<HostAppItem> { isRobloxPackage(it.packageName) }
                .thenBy { it.appName.lowercase() }
        )
    }

    suspend fun cloneInstalledApp(
        packageName: String,
        coverExisting: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val core = BlackBoxCore.get()
            if (coverExisting) {
                val users = core.users.map { it.id }.ifEmpty { listOf(0) }
                var updated = 0
                for (uid in users) {
                    if (core.isInstalled(packageName, uid)) {
                        core.stopPackage(packageName, uid)
                        val res = core.installPackageAsUser(packageName, uid)
                        if (res.success) updated++
                    }
                }
                ActivityLogStore.log(
                    LogEventType.SESSION,
                    "Covered/upgraded $packageName across $updated instance(s)",
                    instanceKey = "$packageName#0",
                    instanceLabel = packageName
                )
                return@runCatching 0
            }

            val nextUserId = findNextFreeUserId(packageName)
            ensureUserExists(nextUserId)
            val res = core.installPackageAsUser(packageName, nextUserId)
            if (!res.success) {
                error(res.msg ?: "Install failed for $packageName")
            }
            ActivityLogStore.log(
                LogEventType.SESSION,
                "Cloned $packageName into Instance #${nextUserId + 1}",
                instanceKey = "$packageName#$nextUserId",
                instanceLabel = "$packageName #${nextUserId + 1}"
            )
            nextUserId
        }
    }

    suspend fun cloneInstalledAppBulk(
        packageName: String,
        count: Int
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val safeCount = count.coerceIn(1, 10)
            var created = 0
            repeat(safeCount) {
                val res = cloneInstalledApp(packageName, coverExisting = false)
                if (res.isSuccess) created++
            }
            if (created == 0) error("Failed to clone $packageName")
            created
        }
    }

    suspend fun installFromApkUri(uri: Uri, count: Int = 1): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val core = BlackBoxCore.get()
            val safeCount = count.coerceIn(1, 10)
            var lastPkg = "unknown"
            var created = 0
            repeat(safeCount) { idx ->
                val targetUser = if (idx == 0 && lastPkg == "unknown") {
                    val users = core.users.map { it.id }.ifEmpty { listOf(0) }
                    users.firstOrNull() ?: 0
                } else {
                    findNextFreeUserId(lastPkg)
                }
                ensureUserExists(targetUser)
                val res = core.installPackageAsUser(uri, targetUser)
                if (res.success) {
                    lastPkg = res.packageName ?: lastPkg
                    created++
                } else if (created == 0) {
                    error(res.msg ?: "APK install failed")
                }
            }
            ActivityLogStore.log(
                LogEventType.SESSION,
                "Installed APK ($lastPkg) into $created instance(s)",
                instanceKey = "$lastPkg#0",
                instanceLabel = lastPkg
            )
            lastPkg to created
        }
    }

    fun launchOnDisplay(
        packageName: String,
        userId: Int,
        displayId: Int,
        deepLinkUri: String? = null
    ): Boolean {
        return try {
            val core = BlackBoxCore.get()
            val intent = if (!deepLinkUri.isNullOrBlank()) {
                Intent(Intent.ACTION_VIEW, Uri.parse(deepLinkUri)).apply {
                    setPackage(packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                BlackBoxCore.getBPackageManager().getLaunchIntentForPackage(packageName, userId)
                    ?: return launchForeground(packageName, userId, deepLinkUri)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (displayId > 0) {
                // Keep each clone's task pinned to its VirtualDisplay instead of reusing Display 0
                intent.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            }
            if (deepLinkUri.isNullOrBlank()) {
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && displayId > 0) {
                ActivityOptions.makeBasic().setLaunchDisplayId(displayId).toBundle()
            } else {
                null
            }
            BlackBoxCore.getBActivityManager().startActivityAms(
                userId, intent, null, null, null, -1, 0, options
            )
            ActivityLogStore.log(
                LogEventType.SESSION,
                if (displayId > 0) "Launched onto Virtual Display #$displayId" else "Launched in foreground",
                instanceKey = "$packageName#$userId",
                instanceLabel = "$packageName #${userId + 1}"
            )
            true
        } catch (e: Exception) {
            ActivityLogStore.log(
                LogEventType.SESSION,
                "Display launch failed: ${e.message}",
                instanceKey = "$packageName#$userId",
                instanceLabel = "$packageName #${userId + 1}",
                isError = true
            )
            false
        }
    }

    suspend fun setGmsEnabledForAllUsers(enabled: Boolean): Int = withContext(Dispatchers.IO) {
        val core = BlackBoxCore.get()
        val users = runCatching { core.users.map { it.id } }.getOrDefault(listOf(0)).ifEmpty { listOf(0) }
        var count = 0
        for (uid in users) {
            runCatching {
                if (enabled) {
                    if (!GmsCore.isInstalledGoogleService(uid)) {
                        GmsCore.installGApps(uid)
                    }
                    count++
                } else {
                    GmsCore.uninstallGApps(uid)
                    count++
                }
            }
        }
        ActivityLogStore.log(
            LogEventType.SYSTEM,
            if (enabled) "Bridged Google Play Services for $count slot(s)" else "Removed Google Play Services bridge for $count slot(s)"
        )
        count
    }

    fun isGmsEnabledAny(): Boolean {
        return runCatching {
            val users = BlackBoxCore.get().users.map { it.id }.ifEmpty { listOf(0) }
            users.any { GmsCore.isInstalledGoogleService(it) }
        }.getOrDefault(false)
    }

    fun launchForeground(packageName: String, userId: Int, deepLinkUri: String? = null): Boolean {
        return try {
            val core = BlackBoxCore.get()
            if (!deepLinkUri.isNullOrBlank()) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLinkUri)).apply {
                    setPackage(packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                core.startActivity(intent, userId)
            } else {
                core.launchApk(packageName, userId)
            }
            ActivityLogStore.log(
                LogEventType.SESSION,
                if (deepLinkUri.isNullOrBlank()) "Launched in foreground" else "Dispatched rejoin target: $deepLinkUri",
                instanceKey = "$packageName#$userId",
                instanceLabel = "$packageName #${userId + 1}"
            )
            true
        } catch (e: Exception) {
            ActivityLogStore.log(
                LogEventType.SESSION,
                "Launch failed: ${e.message}",
                instanceKey = "$packageName#$userId",
                instanceLabel = "$packageName #${userId + 1}",
                isError = true
            )
            false
        }
    }

    fun stopInstance(packageName: String, userId: Int) {
        runCatching {
            BlackBoxCore.get().stopPackage(packageName, userId)
            ActivityLogStore.log(
                LogEventType.SESSION,
                "Force-stopped instance",
                instanceKey = "$packageName#$userId",
                instanceLabel = "$packageName #${userId + 1}"
            )
        }
    }

    fun clearInstanceData(packageName: String, userId: Int) {
        runCatching {
            BlackBoxCore.get().stopPackage(packageName, userId)
            BlackBoxCore.get().clearPackage(packageName, userId)
            ActivityLogStore.log(
                LogEventType.SESSION,
                "Cleared instance app data",
                instanceKey = "$packageName#$userId",
                instanceLabel = "$packageName #${userId + 1}"
            )
        }
    }

    fun deleteInstance(packageName: String, userId: Int) {
        runCatching {
            BlackBoxCore.get().stopPackage(packageName, userId)
            BlackBoxCore.get().uninstallPackageAsUser(packageName, userId)
            ActivityLogStore.log(
                LogEventType.SESSION,
                "Deleted clone instance",
                instanceKey = "$packageName#$userId",
                instanceLabel = "$packageName #${userId + 1}"
            )
        }
    }

    fun getVirtualDataDir(packageName: String, userId: Int): File {
        return BEnvironment.getDataDir(packageName, userId)
    }

    fun getFreeMemoryMb(context: Context): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 2048L
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.availMem / (1024L * 1024L)
    }

    private fun findNextFreeUserId(packageName: String): Int {
        val core = BlackBoxCore.get()
        var uid = 0
        while (uid < 50) {
            if (!core.isInstalled(packageName, uid)) return uid
            uid++
        }
        return 0
    }

    private fun ensureUserExists(userId: Int) {
        val core = BlackBoxCore.get()
        val existing = runCatching { core.users.map { it.id } }.getOrDefault(emptyList())
        if (userId !in existing) {
            runCatching { core.createUser(userId) }
        }
    }

    private fun isInstanceRunning(context: Context, packageName: String): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return runCatching {
            am.runningAppProcesses?.any { it.processName.contains(":p") } == true &&
                BlackBoxCore.get().isInstalled(packageName, 0)
        }.getOrDefault(false)
    }
}
