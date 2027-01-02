package io.nexusclone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.ActivityLogEntry
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.CustomDisplayConfig
import io.nexusclone.data.DiscordAlertConfig
import io.nexusclone.data.DisplayPreset
import io.nexusclone.data.LogEventType
import io.nexusclone.data.RecoveryConfig
import io.nexusclone.data.ScreenOrientationMode
import io.nexusclone.data.ThemeMode
import io.nexusclone.data.ThemePalette
import io.nexusclone.ui.theme.AxiomPillChip
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.ui.theme.NexusAxiomTab
import io.nexusclone.ui.theme.NexusRichSettingCard
import io.nexusclone.ui.theme.NexusSegmentedControl
import io.nexusclone.ui.theme.NexusUnifiedPanel
import io.nexusclone.ui.theme.NexusUnitNumberInput
import io.nexusclone.ui.theme.nexusTextFieldColors
import io.nexusclone.ui.theme.resolveTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 1:1 Axiom Settings screen:
 * Direct horizontal icon-tab bar (`Appearance` · `Engine` · `Automation` · `Controls` · `Webhooks` · `Privacy` · `Logs`)
 * with every single tab rendered inside unified hairline-divided matte panels (`NexusUnifiedPanel`).
 */
@Composable
fun SettingsScreen(
    initialSection: Int = 2,
    clones: List<CloneInstance>,
    recoveryConfig: RecoveryConfig,
    discordConfig: DiscordAlertConfig,
    themeMode: ThemeMode,
    themePalette: ThemePalette,
    screenOrientation: ScreenOrientationMode,
    displayPreset: DisplayPreset,
    liveDisplayFps: Int,
    performanceMode: Boolean,
    startAfterReboot: Boolean,
    customDisplayConfig: CustomDisplayConfig,
    foregroundFallback: Boolean,
    hideRoot: Boolean,
    disableFlagSecure: Boolean,
    daemonEnabled: Boolean,
    gmsEnabled: Boolean,
    controlsMode: ControlsMode,
    controlsDetail: String,
    remoteServerUrl: String?,
    discoveredPairingPort: Int?,
    discoveredConnectPort: Int?,
    isSearchingAdb: Boolean,
    logs: List<ActivityLogEntry>,
    onSaveRecovery: (RecoveryConfig) -> Unit,
    onJoinAllRunningNow: () -> Unit,
    onSaveDiscord: (DiscordAlertConfig) -> Unit,
    onSendDiscordReport: (DiscordAlertConfig) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemePalette: (ThemePalette) -> Unit,
    onSelectOrientation: (ScreenOrientationMode) -> Unit,
    onSelectPreset: (DisplayPreset) -> Unit,
    onSaveLiveFps: (Int) -> Unit,
    onTogglePerformanceMode: (Boolean) -> Unit,
    onToggleStartAfterReboot: (Boolean) -> Unit,
    onSaveCustomDisplay: (CustomDisplayConfig) -> Unit,
    onToggleForegroundFallback: (Boolean) -> Unit,
    onToggleHideRoot: (Boolean) -> Unit,
    onToggleDisableFlagSecure: (Boolean) -> Unit,
    onToggleDaemon: (Boolean) -> Unit,
    onToggleGms: (Boolean) -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onConnectShizuku: () -> Unit,
    onConnectRoot: () -> Unit,
    onStartAdbPairing: () -> Unit,
    onStopAdbPairing: () -> Unit,
    onManualAdbConnect: (String, Int) -> Unit,
    onOpenWirelessDebugSettings: () -> Unit,
    onToggleRemoteServer: (Boolean) -> Unit,
    onCopyRemoteUrl: (String) -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onClearLogs: () -> Unit,
    onCopyDiagnostics: () -> Unit,
    onExportLogcat: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    var activePage by remember(initialSection) {
        mutableStateOf(if (initialSection in 0..6) initialSection else 2)
    }
    var hideUsernames by remember { mutableStateOf(false) }

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Exact Axiom Icon-Tab Bar
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NexusAxiomTab(Icons.Default.Palette, "Appearance", activePage == 2, onClick = { activePage = 2 })
                NexusAxiomTab(Icons.Default.Memory, "Engine", activePage == 3, onClick = { activePage = 3 })
                NexusAxiomTab(Icons.Default.AutoFixHigh, "Automation", activePage == 0, onClick = { activePage = 0 })
                NexusAxiomTab(Icons.Default.Tune, "Controls", activePage == 4, onClick = { activePage = 4 })
                NexusAxiomTab(Icons.Default.Notifications, "Webhooks", activePage == 1, onClick = { activePage = 1 })
                NexusAxiomTab(Icons.Default.VisibilityOff, "Privacy", activePage == 6, onClick = { activePage = 6 })
                NexusAxiomTab(Icons.Default.Terminal, "Logs", activePage == 5, onClick = { activePage = 5 })
            }

            Spacer(Modifier.height(10.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activePage) {
                    2 -> AxiomAppearanceTab(
                        themeMode = themeMode,
                        themePalette = themePalette,
                        screenOrientation = screenOrientation,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectThemePalette = onSelectThemePalette,
                        onSelectOrientation = onSelectOrientation
                    )
                    3 -> AxiomEngineTab(
                        displayPreset = displayPreset,
                        liveDisplayFps = liveDisplayFps,
                        performanceMode = performanceMode,
                        customDisplayConfig = customDisplayConfig,
                        foregroundFallback = foregroundFallback,
                        hideRoot = hideRoot,
                        disableFlagSecure = disableFlagSecure,
                        daemonEnabled = daemonEnabled,
                        gmsEnabled = gmsEnabled,
                        onSelectPreset = onSelectPreset,
                        onSaveLiveFps = onSaveLiveFps,
                        onTogglePerformanceMode = onTogglePerformanceMode,
                        onSaveCustomDisplay = onSaveCustomDisplay,
                        onToggleForegroundFallback = onToggleForegroundFallback,
                        onToggleHideRoot = onToggleHideRoot,
                        onToggleDisableFlagSecure = onToggleDisableFlagSecure,
                        onToggleDaemon = onToggleDaemon,
                        onToggleGms = onToggleGms,
                        onRequestAllFilesAccess = onRequestAllFilesAccess,
                        onRequestBatteryOptimization = onRequestBatteryOptimization
                    )
                    0 -> AxiomAutomationTab(
                        initialConfig = recoveryConfig,
                        startAfterReboot = startAfterReboot,
                        onToggleStartAfterReboot = onToggleStartAfterReboot,
                        onSaveConfig = onSaveRecovery,
                        onJoinAllRunningNow = onJoinAllRunningNow
                    )
                    4 -> AxiomControlsTab(
                        controlsMode = controlsMode,
                        controlsDetail = controlsDetail,
                        remoteServerUrl = remoteServerUrl,
                        discoveredPairingPort = discoveredPairingPort,
                        discoveredConnectPort = discoveredConnectPort,
                        isSearchingAdb = isSearchingAdb,
                        onConnectShizuku = onConnectShizuku,
                        onConnectRoot = onConnectRoot,
                        onStartAdbPairing = onStartAdbPairing,
                        onStopAdbPairing = onStopAdbPairing,
                        onManualAdbConnect = onManualAdbConnect,
                        onOpenWirelessDebugSettings = onOpenWirelessDebugSettings,
                        onToggleRemoteServer = onToggleRemoteServer,
                        onCopyRemoteUrl = onCopyRemoteUrl
                    )
                    1 -> AxiomWebhooksTab(
                        initialDiscord = discordConfig,
                        onSaveDiscord = onSaveDiscord,
                        onSendDiscordReport = onSendDiscordReport
                    )
                    6 -> AxiomPrivacyTab(
                        hideUsernames = hideUsernames,
                        onToggleHideUsernames = { hideUsernames = it }
                    )
                    else -> AxiomLogsTab(
                        logs = logs,
                        onClearLogs = onClearLogs,
                        onCopyDiagnostics = onCopyDiagnostics,
                        onExportLogcat = onExportLogcat,
                        onCheckUpdates = onCheckUpdates
                    )
                }
            }
        }
    }
}

@Composable
private fun AxiomAppearanceTab(
    themeMode: ThemeMode,
    themePalette: ThemePalette,
    screenOrientation: ScreenOrientationMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemePalette: (ThemePalette) -> Unit,
    onSelectOrientation: (ScreenOrientationMode) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            NexusUnifiedPanel {
                NexusRichSettingCard(
                    icon = Icons.Default.Palette,
                    iconTint = HudColors.Cyan,
                    title = "Surface mode",
                    description = "Choose Obsidian dark, crisp Paper light, or Pure Black OLED."
                ) {
                    NexusSegmentedControl(
                        options = ThemeMode.entries.map { it.label },
                        selectedIndex = ThemeMode.entries.indexOf(themeMode).coerceAtLeast(0),
                        onSelect = { onSelectThemeMode(ThemeMode.entries[it]) }
                    )
                }

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.Monitor,
                    iconTint = HudColors.Amber,
                    title = "Screen rotation",
                    description = "Lock the device's own screen upright or sideways."
                ) {
                    NexusSegmentedControl(
                        options = ScreenOrientationMode.entries.map { it.label },
                        selectedIndex = ScreenOrientationMode.entries.indexOf(screenOrientation).coerceAtLeast(0),
                        onSelect = { onSelectOrientation(ScreenOrientationMode.entries[it]) }
                    )
                }
            }
        }

        // Exact Axiom 2-Column Visual Mini-Dashboard Theme Grid (all 7 themes)
        item {
            Text("Dashboard theme", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            val pairs = ThemePalette.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pairs.forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { p ->
                            val preview = resolveTokens(themeMode, p)
                            val selected = p == themePalette
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(HudColors.CardTop)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) preview.accentPrimary else HudColors.BorderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectThemePalette(p) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Mini Axiom wireframe dashboard preview
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(preview.bgTop)
                                        .border(1.dp, preview.cardBorder, RoundedCornerShape(8.dp))
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Mini sidebar
                                    Box(
                                        modifier = Modifier
                                            .width(20.dp)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(preview.cardTop)
                                    )
                                    // Mini main cards
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(preview.accentPrimary)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(preview.cardTop)
                                                .border(1.dp, preview.cardBorder, RoundedCornerShape(5.dp))
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        p.label,
                                        color = if (selected) HudColors.HeadingInk else HudColors.TextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) preview.accentPrimary else Color.Transparent)
                                            .border(1.5.dp, if (selected) preview.accentPrimary else HudColors.BorderStrong, CircleShape)
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AxiomEngineTab(
    displayPreset: DisplayPreset,
    liveDisplayFps: Int,
    performanceMode: Boolean,
    customDisplayConfig: CustomDisplayConfig,
    foregroundFallback: Boolean,
    hideRoot: Boolean,
    disableFlagSecure: Boolean,
    daemonEnabled: Boolean,
    gmsEnabled: Boolean,
    onSelectPreset: (DisplayPreset) -> Unit,
    onSaveLiveFps: (Int) -> Unit,
    onTogglePerformanceMode: (Boolean) -> Unit,
    onSaveCustomDisplay: (CustomDisplayConfig) -> Unit,
    onToggleForegroundFallback: (Boolean) -> Unit,
    onToggleHideRoot: (Boolean) -> Unit,
    onToggleDisableFlagSecure: (Boolean) -> Unit,
    onToggleDaemon: (Boolean) -> Unit,
    onToggleGms: (Boolean) -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestBatteryOptimization: () -> Unit
) {
    var fpsText by remember(liveDisplayFps) { mutableStateOf(liveDisplayFps.toString()) }
    var wText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.width.toString()) }
    var hText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.height.toString()) }
    var dpiText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.dpi.toString()) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            NexusUnifiedPanel {
                NexusRichSettingCard(
                    icon = Icons.Default.Bolt,
                    iconTint = HudColors.Amber,
                    title = "Performance mode",
                    description = "Caps live previews to 2 FPS while farming to minimize CPU & battery load.",
                    checked = performanceMode,
                    onCheckedChange = onTogglePerformanceMode
                )

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.Speed,
                    iconTint = HudColors.Emerald,
                    title = "Live preview FPS",
                    description = "Set your own preview refresh rate independently from resolution (1–60 FPS).",
                    badge = "$liveDisplayFps FPS",
                    badgeColor = HudColors.Emerald
                ) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 5, 10, 15, 20, 30, 60).forEach { f ->
                            AxiomPillChip("$f", liveDisplayFps == f, onClick = { fpsText = "$f"; onSaveLiveFps(f) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        NexusUnitNumberInput(value = fpsText, unit = "FPS", onValueChange = { fpsText = it }, modifier = Modifier.weight(1f))
                        FishyPrimaryPillButton("Set FPS", onClick = {
                            val v = fpsText.toIntOrNull()?.coerceIn(1, 60) ?: liveDisplayFps
                            fpsText = "$v"; onSaveLiveFps(v)
                        })
                    }
                }

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.Monitor,
                    iconTint = HudColors.Cyan,
                    title = "Virtual display resolution",
                    description = "Resolution & DPI for virtual displays (independent from FPS)."
                ) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DisplayPreset.entries.forEach { preset ->
                            AxiomPillChip(
                                label = preset.label.substringBefore(" ·"),
                                selected = displayPreset == preset,
                                onClick = { onSelectPreset(preset) }
                            )
                        }
                    }
                    if (displayPreset == DisplayPreset.CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NexusUnitNumberInput(wText, "W", { wText = it }, Modifier.weight(1f))
                            NexusUnitNumberInput(hText, "H", { hText = it }, Modifier.weight(1f))
                            NexusUnitNumberInput(dpiText, "DPI", { dpiText = it }, Modifier.weight(1f))
                        }
                        FishyPrimaryPillButton("Apply custom resolution", onClick = {
                            onSaveCustomDisplay(
                                CustomDisplayConfig(
                                    width = wText.toIntOrNull()?.coerceIn(240, 1440) ?: 480,
                                    height = hText.toIntOrNull()?.coerceIn(320, 2560) ?: 854,
                                    dpi = dpiText.toIntOrNull()?.coerceIn(100, 480) ?: 180,
                                    fps = liveDisplayFps
                                )
                            )
                        }, modifier = Modifier.fillMaxWidth())
                    }
                }

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.Security,
                    iconTint = HudColors.Cyan,
                    title = "Google Play Services Bridge",
                    description = "Optional GMS bridge (notifications are suppressed automatically).",
                    checked = gmsEnabled,
                    onCheckedChange = onToggleGms
                )

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.Memory,
                    iconTint = HudColors.TextMuted,
                    title = "Foreground fallback",
                    description = "Open clones on the main screen when virtual displays are unsupported.",
                    checked = foregroundFallback,
                    onCheckedChange = onToggleForegroundFallback
                )

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.Security,
                    iconTint = HudColors.Emerald,
                    title = "Hide Root & Disable FLAG_SECURE",
                    description = "Conceal su binaries from cloned apps and allow live preview capture.",
                    checked = hideRoot,
                    onCheckedChange = {
                        onToggleHideRoot(it)
                        onToggleDisableFlagSecure(disableFlagSecure)
                        onToggleDaemon(daemonEnabled)
                    }
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyGhostPillButton("Storage Access", onClick = onRequestAllFilesAccess, modifier = Modifier.weight(1f))
                        FishyGhostPillButton("Battery Unrestricted", onClick = onRequestBatteryOptimization, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AxiomAutomationTab(
    initialConfig: RecoveryConfig,
    startAfterReboot: Boolean,
    onToggleStartAfterReboot: (Boolean) -> Unit,
    onSaveConfig: (RecoveryConfig) -> Unit,
    onJoinAllRunningNow: () -> Unit
) {
    var cfg by remember(initialConfig) { mutableStateOf(initialConfig) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            NexusUnifiedPanel {
                NexusRichSettingCard(
                    icon = Icons.Default.AutoFixHigh,
                    iconTint = HudColors.Emerald,
                    title = "Auto-Join on launch",
                    description = "Automatically joins your Place ID or Private Server when a clone boots.",
                    checked = cfg.autoJoinOnLaunch,
                    onCheckedChange = { cfg = cfg.copy(autoJoinOnLaunch = it); onSaveConfig(cfg) }
                ) {
                    OutlinedTextField(
                        value = cfg.sharedFallbackTarget,
                        onValueChange = { cfg = cfg.copy(sharedFallbackTarget = it) },
                        placeholder = { Text("Place ID, Game URL, or Private Server link", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = nexusTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyPrimaryPillButton("Save target", onClick = { onSaveConfig(cfg) }, modifier = Modifier.weight(1f))
                        FishyGhostPillButton("Join all now", onClick = { onSaveConfig(cfg); onJoinAllRunningNow() }, modifier = Modifier.weight(1f))
                    }
                }

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.RestartAlt,
                    iconTint = HudColors.Cyan,
                    title = "Smart Auto-Rejoin",
                    description = "Monitors Roblox logs to catch Error 267/277/279 disconnects and stalls.",
                    checked = cfg.masterEnabled,
                    onCheckedChange = { cfg = cfg.copy(masterEnabled = it); onSaveConfig(cfg) }
                )

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.Bolt,
                    iconTint = HudColors.Amber,
                    title = "Small servers (Quiet hopper)",
                    description = "Puts each clone in its own low-player public server (private servers untouched).",
                    checked = cfg.preferLowPlayerPublicServers,
                    onCheckedChange = { cfg = cfg.copy(preferLowPlayerPublicServers = it); onSaveConfig(cfg) }
                )

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.PhonelinkSetup,
                    iconTint = HudColors.Emerald,
                    title = "Start after a reboot",
                    description = "Automatically opens NexusClone and starts clones after the device restarts.",
                    checked = startAfterReboot,
                    onCheckedChange = onToggleStartAfterReboot
                )
            }
        }
    }
}

@Composable
private fun AxiomControlsTab(
    controlsMode: ControlsMode,
    controlsDetail: String,
    remoteServerUrl: String?,
    discoveredPairingPort: Int?,
    discoveredConnectPort: Int?,
    isSearchingAdb: Boolean,
    onConnectShizuku: () -> Unit,
    onConnectRoot: () -> Unit,
    onStartAdbPairing: () -> Unit,
    onStopAdbPairing: () -> Unit,
    onManualAdbConnect: (String, Int) -> Unit,
    onOpenWirelessDebugSettings: () -> Unit,
    onToggleRemoteServer: (Boolean) -> Unit,
    onCopyRemoteUrl: (String) -> Unit
) {
    var manualHost by remember { mutableStateOf("127.0.0.1") }
    var manualPort by remember(discoveredConnectPort) { mutableStateOf(discoveredConnectPort?.toString() ?: "") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            NexusUnifiedPanel {
                NexusRichSettingCard(
                    icon = Icons.Default.Tune,
                    iconTint = if (controlsMode == ControlsMode.NONE) HudColors.Crimson else HudColors.Emerald,
                    title = "Controls bridge",
                    description = controlsDetail,
                    statusText = controlsMode.label,
                    statusColor = if (controlsMode == ControlsMode.NONE) HudColors.Crimson else HudColors.Emerald
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyPrimaryPillButton("Shizuku", onClick = onConnectShizuku, modifier = Modifier.weight(1f))
                        FishyGhostPillButton("Root (su)", onClick = onConnectRoot, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyGhostPillButton(
                            if (isSearchingAdb) "Stop Pairing" else "Wireless ADB",
                            onClick = { if (isSearchingAdb) onStopAdbPairing() else onStartAdbPairing() },
                            modifier = Modifier.weight(1f)
                        )
                        FishyGhostPillButton("Dev Options", onClick = onOpenWirelessDebugSettings, modifier = Modifier.weight(1f))
                    }
                    if (discoveredPairingPort != null || discoveredConnectPort != null) {
                        Text(
                            "Discovered ADB · Pairing: ${discoveredPairingPort ?: "—"} · Connect: ${discoveredConnectPort ?: "—"}",
                            color = HudColors.Emerald,
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = manualHost, onValueChange = { manualHost = it }, placeholder = { Text("Host") }, singleLine = true, colors = nexusTextFieldColors(), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1.3f))
                        OutlinedTextField(value = manualPort, onValueChange = { manualPort = it.filter(Char::isDigit) }, placeholder = { Text("Port") }, singleLine = true, colors = nexusTextFieldColors(), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(0.9f))
                        FishyGhostPillButton("Connect", onClick = {
                            val p = manualPort.toIntOrNull() ?: 0
                            if (p > 0) onManualAdbConnect(manualHost, p)
                        })
                    }
                }

                HorizontalDivider(color = HudColors.BorderSubtle)

                NexusRichSettingCard(
                    icon = Icons.Default.Language,
                    iconTint = HudColors.Cyan,
                    title = "Control from your browser",
                    description = "View live frames, tap previews, and Start/Stop clones from your PC on the same Wi-Fi.",
                    statusText = if (remoteServerUrl != null) "Online · $remoteServerUrl" else null,
                    statusColor = HudColors.Emerald,
                    checked = remoteServerUrl != null,
                    onCheckedChange = onToggleRemoteServer
                ) {
                    if (remoteServerUrl != null) {
                        FishyGhostPillButton("Copy $remoteServerUrl", onClick = { onCopyRemoteUrl(remoteServerUrl) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun AxiomWebhooksTab(
    initialDiscord: DiscordAlertConfig,
    onSaveDiscord: (DiscordAlertConfig) -> Unit,
    onSendDiscordReport: (DiscordAlertConfig) -> Unit
) {
    var disc by remember(initialDiscord) { mutableStateOf(initialDiscord) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            NexusUnifiedPanel {
                NexusRichSettingCard(
                    icon = Icons.Default.Notifications,
                    iconTint = HudColors.Cyan,
                    title = "Discord live reports",
                    description = "Sends clean single-card Components V2 reports and problem alerts to Discord.",
                    checked = disc.enabled,
                    onCheckedChange = { disc = disc.copy(enabled = it); onSaveDiscord(disc) }
                ) {
                    OutlinedTextField(
                        value = disc.webhookUrl,
                        onValueChange = { disc = disc.copy(webhookUrl = it) },
                        placeholder = { Text("https://discord.com/api/webhooks/...", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = nexusTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = disc.deviceNickname,
                        onValueChange = { disc = disc.copy(deviceNickname = it) },
                        placeholder = { Text("Device nickname (e.g. Redfinger #1)", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = nexusTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Alerts only", 5 to "5m", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, lbl) ->
                            AxiomPillChip(lbl, disc.reportIntervalMinutes == mins, onClick = { disc = disc.copy(reportIntervalMinutes = mins) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyPrimaryPillButton("Save webhook", onClick = { onSaveDiscord(disc) }, modifier = Modifier.weight(1f))
                        FishyGhostPillButton("Send test report", onClick = { onSaveDiscord(disc); onSendDiscordReport(disc) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AxiomPrivacyTab(
    hideUsernames: Boolean,
    onToggleHideUsernames: (Boolean) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            NexusUnifiedPanel {
                NexusRichSettingCard(
                    icon = Icons.Default.VisibilityOff,
                    iconTint = HudColors.Amber,
                    title = "Hide usernames",
                    description = "Hides account names and pictures in the app. Good for streams and screenshots.",
                    checked = hideUsernames,
                    onCheckedChange = onToggleHideUsernames
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HudColors.tokens.inputBg,
                        border = BorderStroke(1.dp, HudColors.BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Example", color = HudColors.TextSubtle, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (hideUsernames) "Session 01 · •••••••••••" else "Session 01 · @NovaHoney",
                                color = HudColors.HeadingInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AxiomLogsTab(
    logs: List<ActivityLogEntry>,
    onClearLogs: () -> Unit,
    onCopyDiagnostics: () -> Unit,
    onExportLogcat: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf<LogEventType?>(null) }
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val filtered = remember(logs, selectedFilter) {
        if (selectedFilter == null) logs else logs.filter { it.type == selectedFilter }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            NexusUnifiedPanel {
                NexusRichSettingCard(
                    icon = Icons.Default.CheckCircle,
                    iconTint = HudColors.Emerald,
                    title = "Updates & support report",
                    description = "NexusClone v${top.niunaijun.blackboxa.BuildConfig.VERSION_NAME} · Check GitHub Releases or save a clean logcat."
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyPrimaryPillButton("Check Updates", onClick = onCheckUpdates, modifier = Modifier.weight(1f))
                        FishyGhostPillButton("Copy Report", onClick = onCopyDiagnostics, modifier = Modifier.weight(1f))
                    }
                    FishyGhostPillButton("Save Logcat (Replaces Old)", onClick = onExportLogcat, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AxiomPillChip("All", selectedFilter == null, onClick = { selectedFilter = null })
                    AxiomPillChip("Session", selectedFilter == LogEventType.SESSION, onClick = { selectedFilter = LogEventType.SESSION })
                    AxiomPillChip("Recovery", selectedFilter == LogEventType.RECOVERY, onClick = { selectedFilter = LogEventType.RECOVERY })
                }
                FishyGhostPillButton("Clear", onClick = onClearLogs)
            }
        }

        if (filtered.isNotEmpty()) {
            item {
                NexusUnifiedPanel {
                    filtered.take(30).forEachIndexed { idx, e ->
                        if (idx > 0) HorizontalDivider(color = HudColors.BorderSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.message, color = if (e.isError) HudColors.Crimson else HudColors.HeadingInk, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${e.type.label} · ${e.instanceLabel}", color = HudColors.TextSubtle, fontSize = 10.sp)
                            }
                            Text(fmt.format(Date(e.timestampMs)), color = HudColors.TextSubtle, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}
