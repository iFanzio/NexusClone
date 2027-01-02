package io.nexusclone.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.controls.ControlsBridge
import io.nexusclone.controls.RemoteControlServer
import io.nexusclone.controls.WirelessAdbPairingService
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.BackupArchiveInfo
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.CloneProgressState
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.CookieSessionEntry
import io.nexusclone.data.HostAppItem
import io.nexusclone.data.NexusPrefs
import io.nexusclone.data.ScreenOrientationMode
import io.nexusclone.data.ThemeMode
import io.nexusclone.data.ThemePalette
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.AxiomPerformanceEngine
import io.nexusclone.engine.CloneEngineManager
import io.nexusclone.engine.SystemTelemetry
import io.nexusclone.recovery.DiscordAlertSender
import io.nexusclone.ui.screens.AccountsScreen
import io.nexusclone.ui.screens.LibraryScreen
import io.nexusclone.ui.screens.OverviewScreen
import io.nexusclone.ui.screens.PresetsScreen
import io.nexusclone.ui.screens.SessionsScreen
import io.nexusclone.ui.screens.SettingsScreen
import io.nexusclone.ui.theme.AxiomPillChip
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.NexusBadge
import io.nexusclone.ui.theme.NexusSegmentedControl
import io.nexusclone.ui.theme.NexusTheme
import io.nexusclone.ui.theme.NexusToggle
import io.nexusclone.ui.theme.nexusTextFieldColors
import io.nexusclone.vault.CloneBackupManager
import io.nexusclone.vault.CloneFileManager
import io.nexusclone.vault.CookieSessionManager
import io.nexusclone.vault.DiagnosticsExporter
import io.nexusclone.vault.GithubUpdateChecker
import io.nexusclone.vault.ReleaseUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import top.niunaijun.blackboxa.app.AppManager
import java.util.Locale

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

    private fun applyOrientation(mode: ScreenOrientationMode) {
        requestedOrientation = when (mode) {
            ScreenOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ScreenOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ScreenOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ActivityLogStore.init(this)
        ControlsBridge.refreshStatus(this)
        runCatching { Shizuku.addRequestPermissionResultListener(shizukuPermissionListener) }

        val prefs = NexusPrefs(this)
        val bbLoader = AppManager.mBlackBoxLoader
        applyOrientation(prefs.screenOrientationMode)

        setContent {
            var themeMode by remember { mutableStateOf(prefs.themeMode) }
            var themePalette by remember { mutableStateOf(prefs.themePalette) }
            var screenOrientation by remember { mutableStateOf(prefs.screenOrientationMode) }

            NexusTheme(mode = themeMode, palette = themePalette) {
                val activeTokens = HudColors.tokens
                LaunchedEffect(activeTokens.bgTop, activeTokens.navBg, activeTokens.isDark) {
                    runCatching {
                        window.statusBarColor = activeTokens.bgTop.toArgb()
                        window.navigationBarColor = activeTokens.navBg.toArgb()
                        val controller = WindowCompat.getInsetsController(window, window.decorView)
                        controller.isAppearanceLightStatusBars = !activeTokens.isDark
                        controller.isAppearanceLightNavigationBars = !activeTokens.isDark
                    }
                }
                val scope = rememberCoroutineScope()
                // Clean Axiom Architecture: 0=Sessions (default!), 1=Library, 2=Accounts, 3=Settings, 4=Overview, 5=Presets
                var selectedTab by remember { mutableIntStateOf(0) } // Land directly on Axiom Sessions!
                var libraryInitialSubTab by remember { mutableIntStateOf(0) }
                var libraryInitialCloneKey by remember { mutableStateOf<String?>(null) }
                var settingsInitialSection by remember { mutableIntStateOf(-1) }
                var isFullScreenSession by remember { mutableStateOf(false) }

                var clones by remember { mutableStateOf<List<CloneInstance>>(emptyList()) }
                var hostApps by remember { mutableStateOf<List<HostAppItem>>(emptyList()) }
                var cookies by remember { mutableStateOf<List<CookieSessionEntry>>(emptyList()) }
                var backups by remember { mutableStateOf<List<BackupArchiveInfo>>(emptyList()) }
                var isBusy by remember { mutableStateOf(false) }
                var cloneProgress by remember { mutableStateOf<CloneProgressState?>(null) }
                var cloneJob by remember { mutableStateOf<Job?>(null) }
                var telemetry by remember { mutableStateOf(SystemTelemetry.sample(this)) }

                var displayPreset by remember { mutableStateOf(prefs.defaultDisplayPreset) }
                var liveDisplayFps by remember { mutableStateOf(prefs.liveDisplayFps) }
                var performanceMode by remember { mutableStateOf(prefs.performanceMode) }
                var startAfterReboot by remember { mutableStateOf(prefs.startAfterReboot) }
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
                var showQuickThemeDialog by remember { mutableStateOf(false) }
                var showQuickRejoinDialog by remember { mutableStateOf(false) }

                val liveSessions by LiveDisplayManager.sessions.collectAsState()
                val batchStatus by LiveDisplayManager.batchStatus.collectAsState()
                val controlsMode by ControlsBridge.activeMode.collectAsState()
                val controlsDetail by ControlsBridge.statusDetail.collectAsState()
                val remoteServerUrl by RemoteControlServer.runningUrl.collectAsState()
                val logs by ActivityLogStore.logs.collectAsState()
                val pairingPort by WirelessAdbPairingService.discoveredPairingPort.collectAsState()
                val connectPort by WirelessAdbPairingService.discoveredConnectPort.collectAsState()
                val isSearchingAdb by WirelessAdbPairingService.isSearching.collectAsState()

                var updateDialogInfo by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }

                fun toast(msg: String) {
                    Toast.makeText(this@NexusActivity, msg, Toast.LENGTH_SHORT).show()
                }

                fun refreshAll() {
                    scope.launch {
                        isBusy = true
                        clones = CloneEngineManager.getClonedInstances(this@NexusActivity)
                        hostApps = CloneEngineManager.getHostApps(this@NexusActivity)
                        cookies = CookieSessionManager.listSessions(this@NexusActivity)
                        backups = CloneBackupManager.listBackups(this@NexusActivity)
                        isBusy = false
                    }
                }

                LaunchedEffect(Unit) {
                    refreshAll()
                    if (prefs.remoteServerEnabled && RemoteControlServer.runningUrl.value == null) {
                        RemoteControlServer.start(this@NexusActivity, prefs.remoteServerPort)
                    }
                    if (liveSessions.isNotEmpty()) selectedTab = 0
                    if (intent?.getBooleanExtra("extra_auto_start_all", false) == true) {
                        delay(1800L)
                        val latestClones = CloneEngineManager.getClonedInstances(this@NexusActivity)
                        if (latestClones.isNotEmpty()) {
                            selectedTab = 0
                            LiveDisplayManager.startAllStaggered(this@NexusActivity, latestClones)
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    while (true) {
                        telemetry = SystemTelemetry.sample(this@NexusActivity)
                        delay(2500L)
                    }
                }

                val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600

                val navItems = remember {
                    listOf(
                        Triple(0, "Sessions", Icons.Default.Tv),
                        Triple(1, "Library", Icons.Default.Apps),
                        Triple(2, "Accounts", Icons.Default.Person),
                        Triple(3, "Settings", Icons.Default.Settings)
                    )
                }

                val mainContent: @Composable (Modifier) -> Unit = { contentMod ->
                    Box(modifier = contentMod) {
                        when (selectedTab) {
                            0 -> SessionsScreen(
                                clones = clones,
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
                                onEditGameTarget = {
                                    settingsInitialSection = 0
                                    selectedTab = 3
                                },
                                onStartSingleClone = { inst ->
                                    scope.launch {
                                        val ok = LiveDisplayManager.startSession(this@NexusActivity, inst, displayPreset)
                                        if (!ok) toast("Failed to start ${inst.displayLabel}")
                                    }
                                },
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
                                        toast(if (ok) "Joining saved game target..." else "Set a game target in Settings → Automation first")
                                    }
                                },
                                onFullScreenChanged = { isFullScreenSession = it }
                            )

                            1 -> LibraryScreen(
                                clones = clones,
                                hostApps = hostApps,
                                liveSessions = liveSessions,
                                controlsMode = controlsMode,
                                backups = backups,
                                cloneProgress = cloneProgress,
                                initialSubTab = libraryInitialSubTab,
                                initialCloneKey = libraryInitialCloneKey,
                                onBulkCloneHostApp = { app, qty ->
                                    cloneJob?.cancel()
                                    cloneJob = scope.launch {
                                        isBusy = true
                                        cloneProgress = CloneProgressState("Creating ${app.appName}", 0, qty)
                                        try {
                                            val res = CloneEngineManager.cloneInstalledAppBulk(app.packageName, qty) { cur, tot ->
                                                cloneProgress = CloneProgressState("Creating ${app.appName}", cur, tot, "Slot $cur of $tot")
                                            }
                                            toast(res.fold(onSuccess = { "Created $it clone(s) of ${app.appName}" }, onFailure = { "Error: ${it.message}" }))
                                        } finally {
                                            cloneProgress = null
                                            refreshAll()
                                        }
                                    }
                                },
                                onInstallApkBulk = { qty ->
                                    onApkPicked = { uri ->
                                        cloneJob?.cancel()
                                        cloneJob = scope.launch {
                                            isBusy = true
                                            cloneProgress = CloneProgressState("Installing APK", 0, qty)
                                            try {
                                                val res = CloneEngineManager.installFromApkUri(uri, qty) { cur, tot ->
                                                    cloneProgress = CloneProgressState("Installing APK", cur, tot, "Slot $cur of $tot")
                                                }
                                                toast(res.fold(onSuccess = { "Installed ${it.first} (${it.second}×)" }, onFailure = { "APK Error: ${it.message}" }))
                                            } finally {
                                                cloneProgress = null
                                                refreshAll()
                                            }
                                        }
                                    }
                                    apkPickerLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                                },
                                onInstallApkUrl = { url, qty, cover ->
                                    cloneJob?.cancel()
                                    cloneJob = scope.launch {
                                        isBusy = true
                                        cloneProgress = CloneProgressState("Downloading APK", 0, 100, url)
                                        try {
                                            val res = CloneEngineManager.downloadAndInstallApkFromUrl(
                                                context = this@NexusActivity,
                                                rawUrl = url,
                                                count = qty,
                                                coverExisting = cover
                                            ) { detail, cur, tot ->
                                                cloneProgress = CloneProgressState(
                                                    if (cover) "Updating from URL" else "Installing from URL",
                                                    cur,
                                                    tot,
                                                    detail
                                                )
                                            }
                                            toast(res.fold(onSuccess = { "Installed ${it.first} (${it.second}×)" }, onFailure = { "Download Error: ${it.message}" }))
                                        } finally {
                                            cloneProgress = null
                                            refreshAll()
                                        }
                                    }
                                },
                                onOpenDeltaDownload = {
                                    runCatching {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://deltaexploits.gg/delta-executor-android")))
                                    }
                                },
                                onCancelCloneProgress = {
                                    cloneJob?.cancel()
                                    cloneJob = null
                                    cloneProgress = null
                                    toast("Cancelled clone creation")
                                },
                                onUpdateAllClones = {
                                    cloneJob?.cancel()
                                    cloneJob = scope.launch {
                                        val pkgs = clones.map { it.packageName }.distinct()
                                        if (pkgs.isEmpty()) return@launch
                                        isBusy = true
                                        cloneProgress = CloneProgressState("Updating Clones", 0, pkgs.size)
                                        try {
                                            var updatedPkgs = 0
                                            pkgs.forEachIndexed { idx, pkg ->
                                                cloneProgress = CloneProgressState("Updating Clones", idx + 1, pkgs.size, pkg)
                                                val res = CloneEngineManager.cloneInstalledApp(pkg, coverExisting = true)
                                                if (res.isSuccess) updatedPkgs++
                                            }
                                            toast("Updated $updatedPkgs app group(s) without wiping data")
                                        } finally {
                                            cloneProgress = null
                                            refreshAll()
                                        }
                                    }
                                },
                                onRenameClone = { inst, newName ->
                                    prefs.setCustomCloneName(inst.instanceKey, newName)
                                    val resolved = newName.trim().ifBlank {
                                        if (inst.userId == 0) inst.appName else "${inst.appName} #${inst.userId + 1}"
                                    }
                                    LiveDisplayManager.updateSessionLabel(inst.instanceKey, resolved)
                                    toast("Renamed to $resolved")
                                    refreshAll()
                                },
                                onBulkStartClones = { chosen ->
                                    selectedTab = 0
                                    LiveDisplayManager.startAllStaggered(this@NexusActivity, chosen)
                                },
                                onBulkStopClones = { chosen ->
                                    chosen.forEach { inst ->
                                        LiveDisplayManager.stopSession(this@NexusActivity, inst.instanceKey)
                                        CloneEngineManager.stopInstance(inst.packageName, inst.userId)
                                    }
                                    toast("Stopped ${chosen.size} clone(s)")
                                },
                                onBulkDeleteClones = { chosen ->
                                    scope.launch {
                                        chosen.forEach { inst ->
                                            LiveDisplayManager.stopSession(this@NexusActivity, inst.instanceKey)
                                            CloneEngineManager.deleteInstance(inst.packageName, inst.userId)
                                        }
                                        toast("Deleted ${chosen.size} clone(s)")
                                        refreshAll()
                                    }
                                },
                                onStartLive = { inst ->
                                    scope.launch {
                                        val ok = LiveDisplayManager.startSession(this@NexusActivity, inst, displayPreset)
                                        if (ok) selectedTab = 0 else toast("Failed to launch live session")
                                    }
                                },
                                onLaunchForeground = { inst ->
                                    val ok = CloneEngineManager.launchForeground(inst.packageName, inst.userId)
                                    if (!ok) toast("Failed to open ${inst.displayLabel}")
                                },
                                onStopClone = { inst ->
                                    LiveDisplayManager.stopSession(this@NexusActivity, inst.instanceKey)
                                    CloneEngineManager.stopInstance(inst.packageName, inst.userId)
                                    toast("Stopped ${inst.displayLabel}")
                                },
                                onClearData = { inst ->
                                    scope.launch {
                                        LiveDisplayManager.stopSession(this@NexusActivity, inst.instanceKey)
                                        CloneEngineManager.clearInstanceData(inst.packageName, inst.userId)
                                        toast("Cleared data for ${inst.displayLabel}")
                                    }
                                },
                                onDeleteClone = { inst ->
                                    scope.launch {
                                        LiveDisplayManager.stopSession(this@NexusActivity, inst.instanceKey)
                                        CloneEngineManager.deleteInstance(inst.packageName, inst.userId)
                                        toast("Deleted ${inst.displayLabel}")
                                        refreshAll()
                                    }
                                },
                                onOpenControlsSetup = {
                                    settingsInitialSection = 4
                                    selectedTab = 3
                                },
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
                                onBulkDeleteFile = { relPath, useExternal, targetClones ->
                                    scope.launch {
                                        val res = CloneFileManager.deleteFileAcrossClones(relPath, useExternal, targetClones)
                                        toast(res.fold(onSuccess = { "Deleted from $it clone(s)" }, onFailure = { "Delete failed: ${it.message}" }))
                                    }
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

                            2 -> AccountsScreen(
                                clones = clones,
                                cookies = cookies,
                                onRefreshCookies = {
                                    cookies = CookieSessionManager.listSessions(this@NexusActivity)
                                },
                                onApplyCookie = { entry, inst, launchNow ->
                                    scope.launch {
                                        val res = CookieSessionManager.applyCookieToInstance(
                                            this@NexusActivity, entry, inst.packageName, inst.userId
                                        )
                                        res.fold(
                                            onSuccess = {
                                                if (launchNow) {
                                                    toast("Signing '${entry.accountLabel}' into ${inst.displayLabel}...")
                                                    LiveDisplayManager.startSession(this@NexusActivity, inst, displayPreset)
                                                    selectedTab = 0
                                                } else {
                                                    toast("Staged '${entry.accountLabel}' for ${inst.displayLabel}")
                                                }
                                            },
                                            onFailure = { toast("Error: ${it.message}") }
                                        )
                                    }
                                },
                                onDeleteCookies = { ids ->
                                    CookieSessionManager.deleteCookieSessions(this@NexusActivity, ids)
                                    cookies = CookieSessionManager.listSessions(this@NexusActivity)
                                    toast("Deleted ${ids.size} account(s)")
                                },
                                onToast = { toast(it) }
                            )

                            4 -> OverviewScreen(
                                clones = clones,
                                sessions = liveSessions,
                                telemetry = telemetry,
                                controlsMode = controlsMode,
                                remoteServerUrl = remoteServerUrl,
                                logs = logs,
                                onOpenSessions = { selectedTab = 0 },
                                onOpenLibrary = { selectedTab = 1 },
                                onOpenControls = {
                                    settingsInitialSection = 4
                                    selectedTab = 3
                                },
                                onStartAll = {
                                    selectedTab = 0
                                    LiveDisplayManager.startAllStaggered(this@NexusActivity, clones)
                                },
                                onStopAll = { LiveDisplayManager.stopAllSessions(this@NexusActivity) }
                            )

                            5 -> PresetsScreen(
                                activeDefaultMode = prefs.defaultLightMode,
                                globalHeadless = prefs.globalHeadlessEnabled,
                                globalRamTrim = prefs.globalRamTrimLevel,
                                runningCount = liveSessions.size,
                                onApplyPresetGlobal = { preset ->
                                    prefs.defaultLightMode = preset.mode
                                    prefs.globalHeadlessEnabled = preset.headless
                                    prefs.globalRamTrimLevel = preset.ramTrim
                                    clones.forEach { c ->
                                        val updated = prefs.loadInstanceSettings(c.instanceKey).copy(
                                            lightMode = preset.mode,
                                            headlessEnabled = preset.headless,
                                            ramTrimLevel = preset.ramTrim,
                                            fpsLimit = preset.fps,
                                            fastFlagsEnabled = preset.mode != io.nexusclone.data.SessionLightMode.DEFAULT
                                        )
                                        prefs.saveInstanceSettings(c.instanceKey, updated)
                                        AxiomPerformanceEngine.applyFastFlagsForClone(
                                            c.packageName, c.userId, preset.mode, preset.fps, preset.headless
                                        )
                                    }
                                    liveSessions.keys.forEach { k ->
                                        LiveDisplayManager.setLightMode(this@NexusActivity, k, preset.mode)
                                        LiveDisplayManager.setSessionFpsLimit(this@NexusActivity, k, preset.fps)
                                        LiveDisplayManager.setRamTrimLevel(this@NexusActivity, k, preset.ramTrim)
                                        LiveDisplayManager.setHeadlessMode(this@NexusActivity, k, preset.headless)
                                    }
                                    toast("Applied ${preset.name} preset to all clones!")
                                }
                            )

                            else -> SettingsScreen(
                                initialSection = settingsInitialSection,
                                clones = clones,
                                recoveryConfig = recoveryConfig,
                                discordConfig = discordConfig,
                                themeMode = themeMode,
                                themePalette = themePalette,
                                screenOrientation = screenOrientation,
                                displayPreset = displayPreset,
                                liveDisplayFps = liveDisplayFps,
                                performanceMode = performanceMode,
                                startAfterReboot = startAfterReboot,
                                customDisplayConfig = customDisplayConfig,
                                foregroundFallback = foregroundFallback,
                                hideRoot = hideRoot,
                                disableFlagSecure = disableFlagSecure,
                                daemonEnabled = daemonEnabled,
                                gmsEnabled = gmsEnabled,
                                controlsMode = controlsMode,
                                controlsDetail = controlsDetail,
                                remoteServerUrl = remoteServerUrl,
                                discoveredPairingPort = pairingPort,
                                discoveredConnectPort = connectPort,
                                isSearchingAdb = isSearchingAdb,
                                logs = logs,
                                onSaveRecovery = { updated ->
                                    recoveryConfig = updated
                                    prefs.saveRecoveryConfig(updated)
                                    toast("Saved automation settings")
                                },
                                onJoinAllRunningNow = {
                                    LiveDisplayManager.joinAllRunningNow(this@NexusActivity)
                                    toast("Dispatching Auto-Join to running sessions...")
                                },
                                onSaveDiscord = { cfg ->
                                    discordConfig = cfg
                                    prefs.saveDiscordConfig(cfg)
                                    toast("Saved Discord webhook settings")
                                },
                                onSendDiscordReport = { cfg ->
                                    scope.launch {
                                        toast("Sending Live Report to Discord...")
                                        val res = DiscordAlertSender.sendTest(this@NexusActivity, cfg)
                                        toast(res.fold(onSuccess = { "Discord Live Report sent!" }, onFailure = { "Webhook error: ${it.message}" }))
                                    }
                                },
                                onSelectThemeMode = { m ->
                                    themeMode = m
                                    prefs.themeMode = m
                                },
                                onSelectThemePalette = { p ->
                                    themePalette = p
                                    prefs.themePalette = p
                                },
                                onSelectOrientation = { o ->
                                    screenOrientation = o
                                    prefs.screenOrientationMode = o
                                    applyOrientation(o)
                                },
                                onSelectPreset = {
                                    displayPreset = it
                                    prefs.defaultDisplayPreset = it
                                },
                                onSaveLiveFps = { fps ->
                                    val clamped = fps.coerceIn(1, 60)
                                    liveDisplayFps = clamped
                                    prefs.liveDisplayFps = clamped
                                    toast("Live Preview FPS set to $clamped FPS")
                                },
                                onTogglePerformanceMode = { enabled ->
                                    performanceMode = enabled
                                    prefs.performanceMode = enabled
                                    toast(if (enabled) "Performance Mode ON (2 FPS lightweight previews)" else "Performance Mode OFF")
                                },
                                onToggleStartAfterReboot = { enabled ->
                                    startAfterReboot = enabled
                                    prefs.startAfterReboot = enabled
                                    toast(if (enabled) "Auto-start after reboot enabled" else "Auto-start after reboot disabled")
                                },
                                onSaveCustomDisplay = { c ->
                                    customDisplayConfig = c
                                    prefs.customDisplayConfig = c
                                    toast("Saved custom resolution ${c.width}×${c.height} (${c.dpi} DPI)")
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
                                    toast(if (ok) "Root (su) connected!" else "Root access denied or unavailable")
                                },
                                onStartAdbPairing = {
                                    val svc = Intent(this@NexusActivity, WirelessAdbPairingService::class.java)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
                                    toast("Wireless ADB pairing notification started")
                                },
                                onStopAdbPairing = {
                                    stopService(Intent(this@NexusActivity, WirelessAdbPairingService::class.java))
                                },
                                onManualAdbConnect = { host, port ->
                                    val ok = ControlsBridge.connectWirelessAdb(this@NexusActivity, host, port)
                                    toast(if (ok) "Wireless ADB connected ($host:$port)" else "ADB port $host:$port unreachable")
                                },
                                onOpenWirelessDebugSettings = {
                                    runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                                },
                                onToggleRemoteServer = { enabled ->
                                    prefs.remoteServerEnabled = enabled
                                    if (enabled) {
                                        val res = RemoteControlServer.start(this@NexusActivity, prefs.remoteServerPort)
                                        toast(res.fold(onSuccess = { "Web Remote active at $it" }, onFailure = { "Remote failed: ${it.message}" }))
                                    } else {
                                        RemoteControlServer.stop()
                                        toast("Web Remote stopped")
                                    }
                                },
                                onCopyRemoteUrl = { url ->
                                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("NexusClone Remote", url))
                                    toast("Copied $url")
                                },
                                onRequestBatteryOptimization = {
                                    runCatching {
                                        startActivity(
                                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                                data = Uri.parse("package:$packageName")
                                            }
                                        )
                                    }
                                },
                                onClearLogs = {
                                    ActivityLogStore.clear()
                                    toast("Logs cleared")
                                },
                                onCopyDiagnostics = {
                                    val report = DiagnosticsExporter.buildReport(this@NexusActivity, clones.size)
                                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("NexusClone Diagnostics", report))
                                    toast("Diagnostics copied to clipboard")
                                },
                                onExportLogcat = {
                                    scope.launch(Dispatchers.IO) {
                                        val res = DiagnosticsExporter.exportLogcatReplacingOld(this@NexusActivity)
                                        withContext(Dispatchers.Main) {
                                            res.fold(
                                                onSuccess = { path -> toast("Saved logcat (replaced old): $path") },
                                                onFailure = { toast("Logcat export failed: ${it.message}") }
                                            )
                                        }
                                    }
                                },
                                onCheckUpdates = {
                                    scope.launch {
                                        toast("Checking GitHub releases...")
                                        val res = GithubUpdateChecker.checkLatest(this@NexusActivity)
                                        res.fold(
                                            onSuccess = { info ->
                                                if (info.hasUpdate) updateDialogInfo = info
                                                else toast("You're on the latest version (${info.currentVersion})")
                                            },
                                            onFailure = { toast("Update check failed: ${it.message}") }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // Full Axiom Layout: Landscape Left Sidebar (>= 600dp) & Portrait Topbar + Slide-out Drawer
                val sidebarContent: @Composable (onNavigate: () -> Unit) -> Unit = { onNavigate ->
                    Column(
                        modifier = Modifier
                            .width(220.dp)
                            .fillMaxHeight()
                            .background(HudColors.NavBg)
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "NexusClone",
                                color = HudColors.HeadingInk,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            Text(
                                "OVERVIEW",
                                color = HudColors.TextSubtle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            SidebarNavItem("Overview", Icons.Default.Dashboard, selectedTab == 4) {
                                selectedTab = 4; onNavigate()
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                "WORKSPACE",
                                color = HudColors.TextSubtle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            SidebarNavItem("Sessions", Icons.Default.Tv, selectedTab == 0, badgeCount = liveSessions.size) {
                                selectedTab = 0; onNavigate()
                            }
                            SidebarNavItem("Library", Icons.Default.Apps, selectedTab == 1, badgeCount = clones.size) {
                                libraryInitialSubTab = 0; selectedTab = 1; onNavigate()
                            }
                            SidebarNavItem("Presets", Icons.Default.Tune, selectedTab == 5) {
                                selectedTab = 5; onNavigate()
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                "MANAGE",
                                color = HudColors.TextSubtle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            SidebarNavItem("Accounts", Icons.Default.Person, selectedTab == 2, badgeCount = cookies.size) {
                                selectedTab = 2; onNavigate()
                            }
                            SidebarNavItem("Settings", Icons.Default.Settings, selectedTab == 3) {
                                settingsInitialSection = 2; selectedTab = 3; onNavigate()
                            }
                        }

                        // Pinned Live RAM & CPU Footer in Sidebar/Drawer
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = HudColors.tokens.cardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("RAM", color = HudColors.TextSubtle, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    String.format(Locale.US, "%.1f / %.1f GB", telemetry.usedRamGb, telemetry.totalRamGb),
                                    color = HudColors.HeadingInk,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (telemetry.ramPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("CPU", color = HudColors.TextSubtle, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Text("${telemetry.cpuPercent}%", color = HudColors.HeadingInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("v${top.niunaijun.blackboxa.BuildConfig.VERSION_NAME}", color = HudColors.TextSubtle, fontSize = 10.sp)
                        }
                    }
                }

                if (isWideScreen && !isFullScreenSession) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.border(1.dp, HudColors.tokens.cardBorder)) {
                            sidebarContent {}
                        }
                        mainContent(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                    val currentTitle = when (selectedTab) {
                        0 -> "Sessions"
                        1 -> "Library"
                        2 -> "Accounts"
                        4 -> "Overview"
                        5 -> "Presets"
                        else -> "Settings"
                    }
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        gesturesEnabled = !isFullScreenSession,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerContainerColor = HudColors.NavBg,
                                drawerContentColor = HudColors.HeadingInk,
                                modifier = Modifier.width(240.dp)
                            ) {
                                sidebarContent {
                                    scope.launch { drawerState.close() }
                                }
                            }
                        }
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Axiom-style Clean Topbar (Portrait)
                            if (!isFullScreenSession) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(HudColors.NavBg)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                            Icon(Icons.Default.Menu, "Menu", tint = HudColors.HeadingInk)
                                        }
                                        Text(
                                            currentTitle,
                                            color = HudColors.HeadingInk,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        // 1-tap Auto-Rejoin Quick Sheet button right in the Topbar!
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = HudColors.tokens.inputBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (recoveryConfig.masterEnabled) HudColors.Emerald.copy(alpha = 0.5f) else HudColors.tokens.cardBorder
                                            ),
                                            modifier = Modifier.clickable { showQuickRejoinDialog = true }
                                        ) {
                                            Icon(
                                                Icons.Default.AutoFixHigh,
                                                "Quick Auto-Rejoin",
                                                tint = if (recoveryConfig.masterEnabled) HudColors.Emerald else HudColors.TextMuted,
                                                modifier = Modifier.padding(6.dp).size(16.dp)
                                            )
                                        }
                                        // 1-tap Quick Theme Switcher right in the Topbar!
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = HudColors.tokens.inputBg,
                                            border = BorderStroke(1.dp, HudColors.tokens.cardBorder),
                                            modifier = Modifier.clickable { showQuickThemeDialog = true }
                                        ) {
                                            Icon(
                                                if (HudColors.tokens.isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                                "Quick Theme",
                                                tint = HudColors.HeadingInk,
                                                modifier = Modifier.padding(6.dp).size(16.dp)
                                            )
                                        }
                                        if (remoteServerUrl != null) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = HudColors.tokens.inputBg,
                                                border = BorderStroke(1.dp, HudColors.tokens.cardBorder),
                                                modifier = Modifier.clickable {
                                                    settingsInitialSection = 4
                                                    selectedTab = 3
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.Language,
                                                    "Web Remote",
                                                    tint = HudColors.Emerald,
                                                    modifier = Modifier.padding(6.dp).size(16.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = HudColors.tokens.inputBg,
                                            border = BorderStroke(1.dp, HudColors.tokens.cardBorder),
                                            modifier = Modifier.clickable {
                                                settingsInitialSection = 4
                                                selectedTab = 3
                                            }
                                        ) {
                                            Text(
                                                if (controlsMode == ControlsMode.NONE) "Connect" else controlsMode.label,
                                                color = if (controlsMode == ControlsMode.NONE) HudColors.Crimson else HudColors.Emerald,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = HudColors.tokens.cardBorder)
                            }
                            mainContent(Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                }

                // Quick Theme Switcher Dialog (accessible 1-tap from Topbar!)
                if (showQuickThemeDialog) {
                    AlertDialog(
                        onDismissRequest = { showQuickThemeDialog = false },
                        title = { Text("Theme & Palette", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                NexusSegmentedControl(
                                    options = ThemeMode.entries.map { it.label },
                                    selectedIndex = ThemeMode.entries.indexOf(themeMode).coerceAtLeast(0),
                                    onSelect = { idx ->
                                        val m = ThemeMode.entries[idx]
                                        themeMode = m
                                        prefs.themeMode = m
                                    }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ThemePalette.entries.forEach { p ->
                                        AxiomPillChip(
                                            label = p.label,
                                            selected = themePalette == p,
                                            onClick = {
                                                themePalette = p
                                                prefs.themePalette = p
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showQuickThemeDialog = false }) { Text("Done") }
                        }
                    )
                }

                // Quick Auto-Rejoin Dialog (accessible 1-tap from Topbar!)
                if (showQuickRejoinDialog) {
                    var draftTarget by remember(recoveryConfig) { mutableStateOf(recoveryConfig.sharedFallbackTarget) }
                    var draftEnabled by remember(recoveryConfig) { mutableStateOf(recoveryConfig.masterEnabled) }
                    var draftAutoJoin by remember(recoveryConfig) { mutableStateOf(recoveryConfig.autoJoinOnLaunch) }
                    AlertDialog(
                        onDismissRequest = { showQuickRejoinDialog = false },
                        title = { Text("Quick Auto-Rejoin", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Enable Auto-Rejoin", fontSize = 13.sp, color = HudColors.HeadingInk)
                                    NexusToggle(checked = draftEnabled, onCheckedChange = { draftEnabled = it })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Auto-Join on Launch", fontSize = 13.sp, color = HudColors.HeadingInk)
                                    NexusToggle(checked = draftAutoJoin, onCheckedChange = { draftAutoJoin = it })
                                }
                                OutlinedTextField(
                                    value = draftTarget,
                                    onValueChange = { draftTarget = it },
                                    label = { Text("Place ID / Private Server URL") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = nexusTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FishyGhostPillButton(
                                    text = "Join All Running Now",
                                    onClick = {
                                        val updated = recoveryConfig.copy(
                                            masterEnabled = draftEnabled,
                                            autoJoinOnLaunch = draftAutoJoin,
                                            sharedFallbackTarget = draftTarget.trim()
                                        )
                                        recoveryConfig = updated
                                        prefs.saveRecoveryConfig(updated)
                                        LiveDisplayManager.joinAllRunningNow(this@NexusActivity)
                                        showQuickRejoinDialog = false
                                        toast("Joining saved target across running clones...")
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val updated = recoveryConfig.copy(
                                    masterEnabled = draftEnabled,
                                    autoJoinOnLaunch = draftAutoJoin,
                                    sharedFallbackTarget = draftTarget.trim()
                                )
                                recoveryConfig = updated
                                prefs.saveRecoveryConfig(updated)
                                showQuickRejoinDialog = false
                                toast("Auto-Rejoin settings saved")
                            }) { Text("Save") }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                showQuickRejoinDialog = false
                                settingsInitialSection = 0
                                selectedTab = 3
                            }) { Text("Full Settings") }
                        }
                    )
                }

                // Startup Controls Bridge Prompt
                if (showStartupControlsPrompt && controlsMode == ControlsMode.NONE) {
                    AlertDialog(
                        onDismissRequest = { showStartupControlsPrompt = false },
                        title = { Text("Connect Controls Bridge", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Connect Root (su), Shizuku, or Wireless ADB so Live Virtual Displays and touch injection work cleanly.",
                                    fontSize = 13.sp,
                                    color = HudColors.TextMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FishyPrimaryPillButton("Connect Root", onClick = {
                                        val ok = ControlsBridge.connectRoot()
                                        toast(if (ok) "Root (su) connected!" else "Root unavailable")
                                        if (ok) showStartupControlsPrompt = false
                                    }, modifier = Modifier.weight(1f))
                                    FishyGhostPillButton("Shizuku", onClick = {
                                        val ok = ControlsBridge.requestShizukuPermission()
                                        toast(if (ok) "Shizuku connected!" else "Requested Shizuku permission")
                                        if (ok) showStartupControlsPrompt = false
                                    }, modifier = Modifier.weight(1f))
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                showStartupControlsPrompt = false
                                settingsInitialSection = 4
                                selectedTab = 3
                            }) { Text("Wireless ADB") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showStartupControlsPrompt = false }) { Text("Later") }
                        }
                    )
                }

                // In-App GitHub Update Dialog
                updateDialogInfo?.let { info ->
                    AlertDialog(
                        onDismissRequest = { updateDialogInfo = null },
                        title = { Text("Update Available: ${info.latestTag}", fontWeight = FontWeight.Bold) },
                        text = {
                            Text("Current: ${info.currentVersion}\nLatest: ${info.latestTag}\nVariant: ${info.installedVariant}")
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val url = info.apkDownloadUrl ?: info.releaseUrl
                                updateDialogInfo = null
                                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            }) { Text("Download APK") }
                        },
                        dismissButton = {
                            TextButton(onClick = { updateDialogInfo = null }) { Text("Later") }
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener) }
        super.onDestroy()
    }
}

@Composable
private fun SidebarNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) HudColors.NavPillActive else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) HudColors.HeadingInk else HudColors.TextSubtle,
                modifier = Modifier.size(18.dp)
            )
            Text(
                label,
                color = if (selected) HudColors.HeadingInk else HudColors.TextMuted,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
        if (badgeCount > 0) {
            NexusBadge(count = badgeCount, color = if (label == "Sessions") HudColors.Emerald else HudColors.tokens.btnMid)
        }
    }
}
