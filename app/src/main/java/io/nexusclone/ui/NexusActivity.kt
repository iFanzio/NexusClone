package io.nexusclone.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.controls.ControlsBridge
import io.nexusclone.controls.WirelessAdbPairingService
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.BackupArchiveInfo
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.CookieSessionEntry
import io.nexusclone.data.HostAppItem
import io.nexusclone.data.NexusPrefs
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.CloneEngineManager
import io.nexusclone.engine.SystemTelemetry
import io.nexusclone.recovery.DiscordAlertSender
import io.nexusclone.ui.screens.DashboardScreen
import io.nexusclone.ui.screens.RecoveryScreen
import io.nexusclone.ui.screens.SessionsScreen
import io.nexusclone.ui.screens.SettingsScreen
import io.nexusclone.ui.screens.VaultScreen
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.NexusTheme
import io.nexusclone.vault.CloneBackupManager
import io.nexusclone.vault.CloneFileManager
import io.nexusclone.vault.CookieSessionManager
import io.nexusclone.vault.DiagnosticsExporter
import io.nexusclone.vault.GithubUpdateChecker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import top.niunaijun.blackboxa.app.AppManager
import java.io.File

class NexusActivity : ComponentActivity() {

    private var onApkPicked: ((Uri) -> Unit)? = null
    private var onFileImportPicked: ((Uri) -> Unit)? = null

    private val apkPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onApkPicked?.invoke(uri) }

    private val fileImportLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onFileImportPicked?.invoke(uri) }

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, _ ->
        ControlsBridge.refreshStatus(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ActivityLogStore.init(this)
        ControlsBridge.refreshStatus(this)
        runCatching { Shizuku.addRequestPermissionResultListener(shizukuPermissionListener) }

        val prefs = NexusPrefs(this)
        val bbLoader = AppManager.mBlackBoxLoader

        setContent {
            var themeMode by remember { mutableStateOf(prefs.themeMode) }
            var themePalette by remember { mutableStateOf(prefs.themePalette) }

            NexusTheme(mode = themeMode, palette = themePalette) {
                val scope = rememberCoroutineScope()
                var selectedTab by remember { mutableIntStateOf(0) }
                var settingsInitialSection by remember { mutableIntStateOf(0) }
                var vaultInitialCloneKey by remember { mutableStateOf<String?>(null) }
                var isFullScreenSession by remember { mutableStateOf(false) }
                var clones by remember { mutableStateOf<List<CloneInstance>>(emptyList()) }
                var hostApps by remember { mutableStateOf<List<HostAppItem>>(emptyList()) }
                var cookies by remember { mutableStateOf<List<CookieSessionEntry>>(emptyList()) }
                var backups by remember { mutableStateOf<List<BackupArchiveInfo>>(emptyList()) }
                var isBusy by remember { mutableStateOf(false) }
                var telemetry by remember { mutableStateOf(SystemTelemetry.sample(this)) }

                var displayPreset by remember { mutableStateOf(prefs.defaultDisplayPreset) }
                var customDisplayConfig by remember { mutableStateOf(prefs.customDisplayConfig) }
                var liveViewDetailed by remember { mutableStateOf(prefs.liveViewDetailed) }
                var foregroundFallback by remember { mutableStateOf(prefs.preferForegroundFallback) }
                var hideRoot by remember { mutableStateOf(bbLoader.hideRoot()) }
                var disableFlagSecure by remember { mutableStateOf(bbLoader.disableFlagSecure()) }
                var daemonEnabled by remember { mutableStateOf(bbLoader.daemonEnable()) }
                var gmsEnabled by remember { mutableStateOf(CloneEngineManager.isGmsEnabledAny()) }
                var recoveryConfig by remember { mutableStateOf(prefs.loadRecoveryConfig()) }
                var discordConfig by remember { mutableStateOf(prefs.loadDiscordConfig()) }
                var showStartupControlsPrompt by remember {
                    mutableStateOf(ControlsBridge.activeMode.value == ControlsMode.NONE)
                }

                val liveSessions by LiveDisplayManager.sessions.collectAsState()
                val batchStatus by LiveDisplayManager.batchStatus.collectAsState()
                val controlsMode by ControlsBridge.activeMode.collectAsState()
                val controlsDetail by ControlsBridge.statusDetail.collectAsState()
                val logs by ActivityLogStore.logs.collectAsState()
                val pairingPort by WirelessAdbPairingService.discoveredPairingPort.collectAsState()
                val connectPort by WirelessAdbPairingService.discoveredConnectPort.collectAsState()
                val isSearchingAdb by WirelessAdbPairingService.isSearching.collectAsState()

                fun refreshAll() {
                    scope.launch {
                        isBusy = true
                        ControlsBridge.refreshStatus(this@NexusActivity)
                        clones = CloneEngineManager.getClonedInstances(this@NexusActivity)
                        hostApps = CloneEngineManager.getHostApps(this@NexusActivity)
                        cookies = CookieSessionManager.listSessions(this@NexusActivity)
                        backups = CloneBackupManager.listBackups(this@NexusActivity)
                        telemetry = SystemTelemetry.sample(this@NexusActivity)
                        gmsEnabled = CloneEngineManager.isGmsEnabledAny()
                        isBusy = false
                    }
                }

                // Live telemetry ticker (updates CPU %, RAM, and Uptime every 2.5s)
                LaunchedEffect(Unit) {
                    refreshAll()
                    onApkPicked = { uri ->
                        scope.launch {
                            isBusy = true
                            val res = CloneEngineManager.installFromApkUri(uri)
                            toast(
                                res.fold(
                                    onSuccess = { "Installed ${it.first} into Slot #${it.second + 1}" },
                                    onFailure = { "APK install failed: ${it.message}" }
                                )
                            )
                            refreshAll()
                        }
                    }
                    while (true) {
                        delay(2500L)
                        telemetry = SystemTelemetry.sample(this@NexusActivity)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        0 -> DashboardScreen(
                            clones = clones,
                            hostApps = hostApps,
                            liveSessions = liveSessions,
                            controlsMode = controlsMode,
                            controlsDetail = controlsDetail,
                            freeRamMb = telemetry.freeRamMb,
                            isBusy = isBusy,
                            onRefresh = { refreshAll() },
                            onCloneApp = { app, cover ->
                                scope.launch {
                                    isBusy = true
                                    val res = CloneEngineManager.cloneInstalledApp(app.packageName, cover)
                                    toast(
                                        res.fold(
                                            onSuccess = { if (cover) "Upgraded ${app.appName}" else "Cloned ${app.appName} (Slot #${it + 1})" },
                                            onFailure = { "Clone failed: ${it.message}" }
                                        )
                                    )
                                    refreshAll()
                                }
                            },
                            onPickApkFile = {
                                apkPickerLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                            },
                            onLaunchLive = { inst ->
                                scope.launch {
                                    LiveDisplayManager.startSession(this@NexusActivity, inst, displayPreset)
                                    selectedTab = 1
                                }
                            },
                            onLaunchForeground = { inst ->
                                CloneEngineManager.launchForeground(inst.packageName, inst.userId)
                            },
                            onStopInstance = { inst ->
                                LiveDisplayManager.stopSession(this@NexusActivity, inst.instanceKey)
                                toast("Stopped ${inst.displayLabel}")
                            },
                            onClearData = { inst ->
                                CloneEngineManager.clearInstanceData(inst.packageName, inst.userId)
                                toast("Cleared data for ${inst.displayLabel}")
                            },
                            onDeleteInstance = { inst ->
                                LiveDisplayManager.stopSession(this@NexusActivity, inst.instanceKey)
                                CloneEngineManager.deleteInstance(inst.packageName, inst.userId)
                                toast("Deleted ${inst.displayLabel}")
                                refreshAll()
                            },
                            onOpenCloneFiles = { inst ->
                                vaultInitialCloneKey = inst.instanceKey
                                selectedTab = 3
                            },
                            onOpenControls = {
                                settingsInitialSection = 2
                                selectedTab = 4
                            },
                            onConnectRootQuick = {
                                val ok = ControlsBridge.connectRoot()
                                toast(if (ok) "Root connected!" else "Root (su) unavailable")
                            },
                            onConnectShizukuQuick = {
                                val ok = ControlsBridge.requestShizukuPermission()
                                toast(if (ok) "Shizuku connected!" else "Requested Shizuku permission")
                            }
                        )

                        1 -> SessionsScreen(
                            sessions = liveSessions,
                            telemetry = telemetry,
                            isDetailedMode = liveViewDetailed,
                            recoveryConfig = recoveryConfig,
                            batchStatus = batchStatus,
                            onSetDetailedMode = { detailed ->
                                liveViewDetailed = detailed
                                prefs.liveViewDetailed = detailed
                            },
                            onToggleAutoRejoin = { enabled ->
                                val updated = recoveryConfig.copy(masterEnabled = enabled)
                                recoveryConfig = updated
                                prefs.saveRecoveryConfig(updated)
                                toast(if (enabled) "Auto-rejoin enabled" else "Auto-rejoin disabled")
                            },
                            onEditGameTarget = { selectedTab = 2 },
                            onStartAll = { LiveDisplayManager.startAllStaggered(this@NexusActivity, clones) },
                            onRestartRunning = { LiveDisplayManager.restartRunningStaggered(this@NexusActivity, clones) },
                            onCancelBatch = { LiveDisplayManager.cancelBatch() },
                            onStopAll = { LiveDisplayManager.stopAllSessions(this@NexusActivity) },
                            onStopSession = { key -> LiveDisplayManager.stopSession(this@NexusActivity, key) },
                            onRetryPreview = { key ->
                                scope.launch { LiveDisplayManager.retryPreview(this@NexusActivity, key) }
                            },
                            onJoinTarget = { key ->
                                scope.launch {
                                    val ok = LiveDisplayManager.joinTargetOnSession(this@NexusActivity, key)
                                    toast(if (ok) "Joining saved game target..." else "Set a PS link / Place ID in Auto-Join tab first")
                                }
                            },
                            onFullScreenChanged = { isFullScreenSession = it }
                        )

                        2 -> RecoveryScreen(
                            clones = clones,
                            initialConfig = recoveryConfig,
                            initialDiscord = discordConfig,
                            onSaveConfig = { updated ->
                                recoveryConfig = updated
                                prefs.saveRecoveryConfig(updated)
                                toast("Saved Auto-Join & Recovery settings")
                            },
                            onJoinAllRunningNow = {
                                LiveDisplayManager.joinAllRunningNow(this@NexusActivity)
                                toast("Dispatching Auto-Join to running sessions...")
                            },
                            onSaveDiscord = { cfg ->
                                discordConfig = cfg
                                prefs.saveDiscordConfig(cfg)
                                toast("Saved Discord Live Report settings")
                            },
                            onSendDiscordReport = { cfg ->
                                scope.launch {
                                    toast("Sending Live Report to Discord...")
                                    val res = DiscordAlertSender.sendTest(this@NexusActivity, cfg)
                                    toast(res.fold(onSuccess = { "Discord Live Report sent!" }, onFailure = { "Webhook error: ${it.message}" }))
                                }
                            }
                        )

                        3 -> VaultScreen(
                            clones = clones,
                            initialCloneKey = vaultInitialCloneKey,
                            cookies = cookies,
                            backups = backups,
                            onImportFileToDir = { destDir, onDone ->
                                onFileImportPicked = { uri ->
                                    scope.launch {
                                        val res = CloneFileManager.importUriToDir(this@NexusActivity, uri, destDir, "imported_file.txt")
                                        toast(res.fold(onSuccess = { "Imported ${it.name}" }, onFailure = { "Import failed: ${it.message}" }))
                                        onDone()
                                    }
                                }
                                fileImportLauncher.launch(arrayOf("*/*"))
                            },
                            onSyncFileToAllClones = { file, relPath, useExternal ->
                                scope.launch {
                                    val res = CloneFileManager.copyFileToAllClones(file, relPath, useExternal, clones)
                                    toast(res.fold(onSuccess = { "Synced ${file.name} to $it other clone(s)" }, onFailure = { "Sync failed: ${it.message}" }))
                                }
                            },
                            onSaveCookie = { lbl, key, raw, pass ->
                                CookieSessionManager.saveCookieSession(this@NexusActivity, lbl, key, raw, pass)
                                cookies = CookieSessionManager.listSessions(this@NexusActivity)
                                toast("Cookie session encrypted & saved")
                            },
                            onApplyCookie = { entry, inst, pass, launchNow ->
                                scope.launch {
                                    val res = CookieSessionManager.applyCookieToInstance(
                                        this@NexusActivity, entry, inst.packageName, inst.userId, pass
                                    )
                                    res.fold(
                                        onSuccess = {
                                            if (launchNow) {
                                                toast("Signing '${entry.accountLabel}' into ${inst.displayLabel}...")
                                                LiveDisplayManager.startSession(this@NexusActivity, inst, displayPreset)
                                                selectedTab = 1
                                            } else {
                                                toast("Staged '${entry.accountLabel}' for ${inst.displayLabel}")
                                            }
                                        },
                                        onFailure = { toast("Error: ${it.message}") }
                                    )
                                }
                            },
                            onDeleteCookie = { id ->
                                CookieSessionManager.deleteCookieSession(this@NexusActivity, id)
                                cookies = CookieSessionManager.listSessions(this@NexusActivity)
                            },
                            onCreateBackup = { selected ->
                                scope.launch {
                                    isBusy = true
                                    val res = CloneBackupManager.createBackup(this@NexusActivity, selected)
                                    toast(res.fold(onSuccess = { "Exported ${it.fileName}" }, onFailure = { "Backup failed: ${it.message}" }))
                                    backups = CloneBackupManager.listBackups(this@NexusActivity)
                                    isBusy = false
                                }
                            },
                            onRestoreBackup = { path ->
                                scope.launch {
                                    isBusy = true
                                    val res = CloneBackupManager.restoreBackup(this@NexusActivity, path)
                                    toast(res.fold(onSuccess = { "Restored $it clone(s)" }, onFailure = { "Restore failed: ${it.message}" }))
                                    refreshAll()
                                }
                            },
                            onDeleteBackup = { path ->
                                CloneBackupManager.deleteBackup(path)
                                backups = CloneBackupManager.listBackups(this@NexusActivity)
                            }
                        )

                        else -> SettingsScreen(
                            initialSection = settingsInitialSection,
                            themeMode = themeMode,
                            themePalette = themePalette,
                            displayPreset = displayPreset,
                            customDisplayConfig = customDisplayConfig,
                            foregroundFallback = foregroundFallback,
                            hideRoot = hideRoot,
                            disableFlagSecure = disableFlagSecure,
                            daemonEnabled = daemonEnabled,
                            gmsEnabled = gmsEnabled,
                            controlsMode = controlsMode,
                            controlsDetail = controlsDetail,
                            discoveredPairingPort = pairingPort,
                            discoveredConnectPort = connectPort,
                            isSearchingAdb = isSearchingAdb,
                            logs = logs,
                            onSelectThemeMode = { m ->
                                themeMode = m
                                prefs.themeMode = m
                            },
                            onSelectThemePalette = { p ->
                                themePalette = p
                                prefs.themePalette = p
                            },
                            onSelectPreset = {
                                displayPreset = it
                                prefs.defaultDisplayPreset = it
                            },
                            onSaveCustomDisplay = { c ->
                                customDisplayConfig = c
                                prefs.customDisplayConfig = c
                                toast("Saved custom display ${c.width}×${c.height} @ ${c.fps} FPS")
                            },
                            onToggleForegroundFallback = {
                                foregroundFallback = it
                                prefs.preferForegroundFallback = it
                            },
                            onToggleHideRoot = {
                                hideRoot = it
                                bbLoader.invalidHideRoot(it)
                            },
                            onToggleDisableFlagSecure = {
                                disableFlagSecure = it
                                bbLoader.invalidDisableFlagSecure(it)
                            },
                            onToggleDaemon = {
                                daemonEnabled = it
                                bbLoader.invalidDaemonEnable(it)
                            },
                            onToggleGms = { enabled ->
                                scope.launch {
                                    isBusy = true
                                    CloneEngineManager.setGmsEnabledForAllUsers(enabled)
                                    gmsEnabled = enabled
                                    isBusy = false
                                    toast(if (enabled) "Google Play Services bridged" else "Google Play Services removed")
                                }
                            },
                            onRequestAllFilesAccess = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    runCatching {
                                        startActivity(
                                            Intent(
                                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                                Uri.parse("package:$packageName")
                                            )
                                        )
                                    }
                                }
                            },
                            onConnectShizuku = {
                                val ok = ControlsBridge.requestShizukuPermission()
                                toast(if (ok) "Shizuku connected!" else "Requested Shizuku permission")
                            },
                            onConnectRoot = {
                                val ok = ControlsBridge.connectRoot()
                                toast(if (ok) "Root connected!" else "Root (su) unavailable")
                            },
                            onStartAdbPairing = {
                                WirelessAdbPairingService.start(this@NexusActivity)
                                toast("Pairing discovery started — check notification")
                            },
                            onStopAdbPairing = {
                                WirelessAdbPairingService.stop(this@NexusActivity)
                            },
                            onManualAdbConnect = { host, port ->
                                scope.launch {
                                    val ok = ControlsBridge.connectWirelessAdb(this@NexusActivity, host, port)
                                    toast(if (ok) "Connected to $host:$port" else "Could not reach $host:$port")
                                }
                            },
                            onOpenWirelessDebugSettings = {
                                runCatching {
                                    startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                                }.onFailure {
                                    startActivity(Intent(Settings.ACTION_SETTINGS))
                                }
                            },
                            onRequestBatteryOptimization = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    runCatching {
                                        startActivity(
                                            Intent(
                                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                                Uri.parse("package:$packageName")
                                            )
                                        )
                                    }
                                }
                            },
                            onClearLogs = {
                                ActivityLogStore.clear()
                                toast("Cleared local logs")
                            },
                            onCopyDiagnostics = { copyDiagnostics(clones.size) },
                            onCheckUpdates = {
                                scope.launch {
                                    toast("Checking GitHub releases...")
                                    val res = GithubUpdateChecker.checkLatest(this@NexusActivity)
                                    res.fold(
                                        onSuccess = { info ->
                                            if (info.hasUpdate) {
                                                toast("Update ${info.latestTag} (${info.installedVariant}) found — opening download")
                                                GithubUpdateChecker.openDownloadUrl(
                                                    this@NexusActivity,
                                                    info.apkDownloadUrl ?: info.releaseUrl
                                                )
                                            } else {
                                                toast("Up to date (${info.latestTag} · ${info.installedVariant})")
                                            }
                                        },
                                        onFailure = { err ->
                                            toast("Update check failed: ${err.message}")
                                        }
                                    )
                                }
                            }
                        )
                    }

                    // Startup Controls Bridge reminder when switching to a new device
                    if (showStartupControlsPrompt && controlsMode == ControlsMode.NONE) {
                        AlertDialog(
                            onDismissRequest = { showStartupControlsPrompt = false },
                            containerColor = HudColors.DialogBg,
                            title = { Text("Connect Controls Bridge", color = HudColors.HeadingInk) },
                            text = {
                                Text(
                                    "Connect Root (su), Shizuku, or Wireless ADB now so cloning, Live Virtual Displays, and touch input are ready on this device.",
                                    color = HudColors.TextMuted,
                                    fontSize = 13.sp
                                )
                            },
                            confirmButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FishyGhostPillButton("Root (su)", onClick = {
                                        showStartupControlsPrompt = false
                                        val ok = ControlsBridge.connectRoot()
                                        toast(if (ok) "Root connected!" else "Root (su) unavailable")
                                    })
                                    FishyPrimaryPillButton("Shizuku", onClick = {
                                        showStartupControlsPrompt = false
                                        val ok = ControlsBridge.requestShizukuPermission()
                                        toast(if (ok) "Shizuku connected!" else "Requested Shizuku permission")
                                    })
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showStartupControlsPrompt = false }) { Text("Later") }
                            }
                        )
                    }

                    // Floating Frosted Full-Pill Navigation Bar (hidden while FullScreenLiveViewer is active)
                    if (!isFullScreenSession || selectedTab != 1) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(HudColors.NavBg)
                                .border(1.dp, HudColors.BorderSubtle, RoundedCornerShape(50))
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tabs = listOf(
                                "Dashboard" to Icons.Default.Dashboard,
                                "Live" to Icons.Default.Tv,
                                "Auto" to Icons.Default.AutoFixHigh,
                                "Vault" to Icons.Default.Lock,
                                "Settings" to Icons.Default.Settings
                            )
                            tabs.forEachIndexed { idx, (label, icon) ->
                                val selected = selectedTab == idx
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) HudColors.NavPillActive else Color.Transparent)
                                        .then(
                                            if (selected) Modifier.border(1.dp, HudColors.BorderSubtle, RoundedCornerShape(50))
                                            else Modifier
                                        )
                                        .clickable { selectedTab = idx }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = label,
                                        tint = if (selected) HudColors.HeadingInk else HudColors.TextSubtle,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        label,
                                        color = if (selected) HudColors.HeadingInk else HudColors.TextSubtle,
                                        fontSize = 9.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener) }
        super.onDestroy()
    }

    private fun copyDiagnostics(cloneCount: Int) {
        val report = DiagnosticsExporter.buildReport(this, cloneCount)
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("NexusClone Diagnostics", report))
        toast("Diagnostics report copied to clipboard")
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
