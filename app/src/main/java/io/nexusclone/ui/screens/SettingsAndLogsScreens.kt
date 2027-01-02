package io.nexusclone.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.ui.theme.nexusTextFieldColors
import io.nexusclone.ui.theme.resolveTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    initialSection: Int = 0,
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
    // null = grouped Settings index; 0..5 = full-width drill-down sub-page
    var activePage by remember(initialSection) {
        mutableStateOf(if (initialSection >= 0) initialSection else null)
    }

    val pageTitle = when (activePage) {
        0 -> "Auto-Rejoin"
        1 -> "Webhooks"
        2 -> "Appearance"
        3 -> "Engine & Display"
        4 -> "Controls Bridge"
        5 -> "Logs & Updates"
        else -> "Settings"
    }

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (activePage == null) {
                Text(
                    "Settings",
                    color = HudColors.HeadingInk,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        SettingsGroupCard(title = "GAMEPLAY") {
                            SettingsListRow(
                                icon = Icons.Default.AutoFixHigh,
                                title = "Auto-Rejoin",
                                value = buildString {
                                    append(if (recoveryConfig.masterEnabled) "On" else "Off")
                                    if (recoveryConfig.preferLowPlayerPublicServers) append(" · Small Servers")
                                },
                                onClick = { activePage = 0 }
                            )
                            HorizontalDivider(color = HudColors.tokens.cardBorder)
                            SettingsListRow(
                                icon = Icons.Default.Notifications,
                                title = "Webhooks",
                                value = if (discordConfig.enabled) {
                                    if (discordConfig.reportIntervalMinutes > 0) "Every ${discordConfig.reportIntervalMinutes}m" else "Alerts Only"
                                } else "Off",
                                onClick = { activePage = 1 }
                            )
                        }
                    }

                    item {
                        SettingsGroupCard(title = "INTERFACE") {
                            SettingsListRow(
                                icon = Icons.Default.Palette,
                                title = "Appearance",
                                value = "${themeMode.label} · ${themePalette.label}",
                                onClick = { activePage = 2 }
                            )
                        }
                    }

                    item {
                        SettingsGroupCard(title = "SYSTEM") {
                            SettingsListRow(
                                icon = Icons.Default.Memory,
                                title = "Engine & Display",
                                value = displayPreset.label.substringBefore(" ·"),
                                onClick = { activePage = 3 }
                            )
                            HorizontalDivider(color = HudColors.tokens.cardBorder)
                            SettingsListRow(
                                icon = Icons.Default.Tune,
                                title = "Controls Bridge",
                                value = controlsMode.label,
                                valueColor = if (controlsMode == ControlsMode.NONE) HudColors.Crimson else HudColors.Emerald,
                                onClick = { activePage = 4 }
                            )
                            HorizontalDivider(color = HudColors.tokens.cardBorder)
                            SettingsListRow(
                                icon = Icons.Default.Terminal,
                                title = "Logs & Updates",
                                value = "v${top.niunaijun.blackboxa.BuildConfig.VERSION_NAME}",
                                onClick = { activePage = 5 }
                            )
                        }
                    }
                }
            } else {
                // Full-width Drill-Down Sub-Page with crisp Back Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = { activePage = null }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = HudColors.HeadingInk, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        pageTitle,
                        color = HudColors.HeadingInk,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(10.dp))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (activePage) {
                        0 -> AutomationSettingsSection(
                            clones = clones,
                            initialConfig = recoveryConfig,
                            startAfterReboot = startAfterReboot,
                            onToggleStartAfterReboot = onToggleStartAfterReboot,
                            onSaveConfig = onSaveRecovery,
                            onJoinAllRunningNow = onJoinAllRunningNow
                        )
                        1 -> WebhooksSettingsSection(
                            initialDiscord = discordConfig,
                            onSaveDiscord = onSaveDiscord,
                            onSendDiscordReport = onSendDiscordReport
                        )
                        2 -> AppearanceSection(
                            themeMode = themeMode,
                            themePalette = themePalette,
                            screenOrientation = screenOrientation,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectThemePalette = onSelectThemePalette,
                            onSelectOrientation = onSelectOrientation
                        )
                        3 -> EngineSettingsSection(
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
                        4 -> ControlsSetupSection(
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
                        else -> LogsAndSystemSection(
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
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = HudColors.TextSubtle,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        HudCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsListRow(
    icon: ImageVector,
    title: String,
    value: String,
    valueColor: Color = HudColors.TextMuted,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, null, tint = HudColors.HeadingInk, modifier = Modifier.size(19.dp))
            Text(title, color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Icon(Icons.Default.ChevronRight, null, tint = HudColors.TextSubtle, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AutomationSettingsSection(
    clones: List<CloneInstance>,
    initialConfig: RecoveryConfig,
    startAfterReboot: Boolean,
    onToggleStartAfterReboot: (Boolean) -> Unit,
    onSaveConfig: (RecoveryConfig) -> Unit,
    onJoinAllRunningNow: () -> Unit
) {
    var cfg by remember(initialConfig) { mutableStateOf(initialConfig) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Game Auto-Join Target", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    ToggleRow("Auto-Join on Launch", "Automatically joins your Place ID or Private Server when a clone boots", cfg.autoJoinOnLaunch) {
                        cfg = cfg.copy(autoJoinOnLaunch = it)
                    }
                    ToggleRow("Start After Reboot", "Automatically opens NexusClone and starts clones after your device reboots", startAfterReboot, onToggleStartAfterReboot)
                    OutlinedTextField(
                        value = cfg.sharedFallbackTarget,
                        onValueChange = { cfg = cfg.copy(sharedFallbackTarget = it) },
                        label = { Text("Place ID, Game URL, or Private Server Link") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = nexusTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyPrimaryPillButton("Save", onClick = { onSaveConfig(cfg) }, modifier = Modifier.weight(1f))
                        FishyGhostPillButton("Join All Now", onClick = {
                            onSaveConfig(cfg)
                            onJoinAllRunningNow()
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Smart Auto-Rejoin", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    ToggleRow("Enable Auto-Rejoin", "Monitors running clones and brings them back automatically", cfg.masterEnabled) {
                        cfg = cfg.copy(masterEnabled = it)
                    }
                    ToggleRow("Roblox Log State Detection", "Reads Roblox's log to respect teleports and catch Error 267/277/279 fast", cfg.robloxLogDetectionEnabled) {
                        cfg = cfg.copy(robloxLogDetectionEnabled = it)
                    }
                    ToggleRow("Small Servers (Quiet Hopper)", "Puts each clone in its own low-player public server (private servers untouched)", cfg.preferLowPlayerPublicServers) {
                        cfg = cfg.copy(preferLowPlayerPublicServers = it)
                    }
                    ToggleRow("Wait When Offline", "Pauses retries when Wi-Fi drops and resumes as soon as internet returns", cfg.networkRecoveryEnabled) {
                        cfg = cfg.copy(networkRecoveryEnabled = it)
                    }
                    ToggleRow("Freeze Watchdog", "Restarts frozen clones after ${cfg.unchangedScreenMinutes} min of unchanged frames", cfg.unchangedScreenEnabled) {
                        cfg = cfg.copy(unchangedScreenEnabled = it)
                    }

                    Text("Timed Rejoin (Clears RAM Buildup)", color = HudColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "1h", 120 to "2h", 240 to "4h", 360 to "6h", 720 to "12h")
                            .forEach { (mins, lbl) ->
                                FilterChip(
                                    selected = cfg.scheduledRestartMinutes == mins,
                                    onClick = { cfg = cfg.copy(scheduledRestartMinutes = mins) },
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                    }

                    FishyPrimaryPillButton("Save Auto-Rejoin", onClick = { onSaveConfig(cfg) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Auto-Clicker Defaults", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    ToggleRow("Safe Auto-Tapping", "Pauses taps while you touch the screen, load, teleport, or disconnect", cfg.safeAutoTapEnabled) {
                        cfg = cfg.copy(safeAutoTapEnabled = it)
                    }
                    ToggleRow("Share Points Across All Clones", "Points recorded in Full View are shared by all running instances (${cfg.sharedAutoClickPoints.size} pt saved)", cfg.shareAutoClickPoints) {
                        cfg = cfg.copy(shareAutoClickPoints = it)
                    }
                    FishyPrimaryPillButton("Save Auto-Clicker", onClick = { onSaveConfig(cfg) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun WebhooksSettingsSection(
    initialDiscord: DiscordAlertConfig,
    onSaveDiscord: (DiscordAlertConfig) -> Unit,
    onSendDiscordReport: (DiscordAlertConfig) -> Unit
) {
    var discord by remember(initialDiscord) { mutableStateOf(initialDiscord) }
    var newWebhookInput by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Discord Live Reports & Alerts", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    ToggleRow("Enable Discord Webhook", "Posts sleek monochrome Live Report cards with device performance & clone status", discord.enabled) {
                        discord = discord.copy(enabled = it)
                    }
                    ToggleRow("Alert on Account Lock / Ban / Warn", "Sends an alert if Roblox locks, bans, warns, or signs out an account", discord.alertOnAccountIssue) {
                        discord = discord.copy(alertOnAccountIssue = it)
                    }
                    ToggleRow("Alert on Repeated Disconnects", "Notifies you if a clone disconnects repeatedly (never spams normal joins)", discord.alertOnDisconnect) {
                        discord = discord.copy(alertOnDisconnect = it)
                    }
                    ToggleRow("Hide Names Behind Spoilers", "Wraps account names in ||spoilers|| inside Discord posts", discord.spoilerAccountNames) {
                        discord = discord.copy(spoilerAccountNames = it)
                    }

                    Text("Live Report Interval", color = HudColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "Off", 5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, lbl) ->
                            FilterChip(
                                selected = discord.reportIntervalMinutes == mins,
                                onClick = { discord = discord.copy(reportIntervalMinutes = mins) },
                                label = { Text(lbl, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = newWebhookInput,
                        onValueChange = { newWebhookInput = it },
                        label = { Text(if (discord.webhookUrl.isNotBlank()) "Webhook saved (leave blank to keep)" else "Paste Discord Webhook URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = discord.deviceNickname,
                        onValueChange = { discord = discord.copy(deviceNickname = it) },
                        label = { Text("Device nickname (e.g. Redfinger VIP-1)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyPrimaryPillButton(
                            "Save",
                            onClick = {
                                val resolved = discord.copy(webhookUrl = newWebhookInput.ifBlank { discord.webhookUrl })
                                discord = resolved
                                newWebhookInput = ""
                                onSaveDiscord(resolved)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FishyGhostPillButton(
                            "Send Report",
                            onClick = {
                                val resolved = discord.copy(webhookUrl = newWebhookInput.ifBlank { discord.webhookUrl })
                                discord = resolved
                                onSaveDiscord(resolved)
                                onSendDiscordReport(resolved)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FishyGhostPillButton(
                            "Remove",
                            onClick = {
                                discord = discord.copy(webhookUrl = "", enabled = false)
                                newWebhookInput = ""
                                onSaveDiscord(discord)
                            },
                            textColor = HudColors.Crimson
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceSection(
    themeMode: ThemeMode,
    themePalette: ThemePalette,
    screenOrientation: ScreenOrientationMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemePalette: (ThemePalette) -> Unit,
    onSelectOrientation: (ScreenOrientationMode) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Theme Mode", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { m ->
                            if (themeMode == m) {
                                FishyPrimaryPillButton(m.label, onClick = { onSelectThemeMode(m) }, modifier = Modifier.weight(1f))
                            } else {
                                FishyGhostPillButton(m.label, onClick = { onSelectThemeMode(m) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Screen Orientation", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScreenOrientationMode.entries.forEach { o ->
                            if (screenOrientation == o) {
                                FishyPrimaryPillButton(o.label, onClick = { onSelectOrientation(o) }, modifier = Modifier.weight(1f))
                            } else {
                                FishyGhostPillButton(o.label, onClick = { onSelectOrientation(o) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Color Palette", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThemePalette.entries.forEach { p ->
                            val preview = resolveTokens(themeMode, p)
                            val selected = p == themePalette
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onSelectThemePalette(p) }
                            ) {
                                // Mini-phone preview card (inspired by reference Appearance UI)
                                Box(
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Brush.verticalGradient(listOf(preview.bgTop, preview.bgBottom)))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) preview.accentPrimary else preview.cardBorder,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .padding(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Mini top pill
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.75f)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(preview.navPillActive)
                                        )
                                        // Mini frosted card
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(preview.cardTop)
                                                .padding(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp, 12.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(preview.artTop)
                                            )
                                        }
                                        // Mini bottom dock
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(preview.accentPrimary)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(42.dp)
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(preview.navBg)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    p.label,
                                    color = if (selected) HudColors.HeadingInk else HudColors.TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineSettingsSection(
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
    var wText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.width.toString()) }
    var hText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.height.toString()) }
    var dpiText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.dpi.toString()) }
    var fpsText by remember(liveDisplayFps) { mutableStateOf(liveDisplayFps.toString()) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Live Display Resolution", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Choose resolution & DPI independently from FPS.", color = HudColors.TextMuted, fontSize = 11.sp)
                    DisplayPreset.entries.forEach { preset ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (preset == DisplayPreset.CUSTOM) {
                                    "Custom (${customDisplayConfig.width}×${customDisplayConfig.height} · ${customDisplayConfig.dpi} DPI)"
                                } else preset.label,
                                color = HudColors.TextPrimary,
                                fontSize = 12.sp
                            )
                            FilterChip(
                                selected = displayPreset == preset,
                                onClick = { onSelectPreset(preset) },
                                label = { Text(if (displayPreset == preset) "Active" else "Use", fontSize = 10.sp) }
                            )
                        }
                    }

                    if (displayPreset == DisplayPreset.CUSTOM) {
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = wText,
                                onValueChange = { wText = it.filter(Char::isDigit) },
                                label = { Text("Width") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = hText,
                                onValueChange = { hText = it.filter(Char::isDigit) },
                                label = { Text("Height") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dpiText,
                                onValueChange = { dpiText = it.filter(Char::isDigit) },
                                label = { Text("DPI") },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        FishyPrimaryPillButton(
                            "Apply Custom Resolution",
                            onClick = {
                                onSaveCustomDisplay(
                                    CustomDisplayConfig(
                                        width = wText.toIntOrNull()?.coerceIn(240, 1440) ?: 480,
                                        height = hText.toIntOrNull()?.coerceIn(320, 2560) ?: 854,
                                        dpi = dpiText.toIntOrNull()?.coerceIn(100, 480) ?: 180,
                                        fps = liveDisplayFps
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live Preview FPS", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        HudStatusPill("$liveDisplayFps FPS", HudColors.Cyan)
                    }
                    Text(
                        "Set your own preview refresh rate (1–60 FPS). Lower FPS saves CPU when running many clones.",
                        color = HudColors.TextMuted,
                        fontSize = 11.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 5, 10, 15, 20, 30, 60).forEach { quickFps ->
                            FilterChip(
                                selected = liveDisplayFps == quickFps,
                                onClick = {
                                    fpsText = quickFps.toString()
                                    onSaveLiveFps(quickFps)
                                },
                                label = { Text("$quickFps", fontSize = 10.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = fpsText,
                            onValueChange = { fpsText = it.filter(Char::isDigit) },
                            label = { Text("Custom FPS (1-60)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FishyPrimaryPillButton(
                            "Set FPS",
                            onClick = {
                                val v = fpsText.toIntOrNull()?.coerceIn(1, 60) ?: liveDisplayFps
                                fpsText = v.toString()
                                onSaveLiveFps(v)
                            }
                        )
                    }
                }
            }
        }
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Virtual Engine", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    ToggleRow("Performance Mode (Lighter Sessions)", "Caps live previews to 2 FPS while farming to minimize CPU & battery load", performanceMode, onTogglePerformanceMode)
                    ToggleRow("Google Play Services Bridge", "Optional GMS bridge (notifications are suppressed automatically)", gmsEnabled, onToggleGms)
                    ToggleRow("Open without Live preview", "Foreground fallback when secondary displays are unsupported", foregroundFallback, onToggleForegroundFallback)
                    ToggleRow("Hide Root inside Clones", "Mask su/Magisk traces from virtualized apps", hideRoot, onToggleHideRoot)
                    ToggleRow("Disable FLAG_SECURE", "Allow live preview capture of protected surfaces", disableFlagSecure, onToggleDisableFlagSecure)
                    ToggleRow("Persistent Daemon Service", "Keep virtual engine process alive in background", daemonEnabled, onToggleDaemon)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FishyGhostPillButton("All Files Access", onClick = onRequestAllFilesAccess, modifier = Modifier.weight(1f))
                FishyGhostPillButton("Ignore Battery Opt", onClick = onRequestBatteryOptimization, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ControlsSetupSection(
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
    var manualPort by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Controls Bridge", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        HudStatusPill(controlsMode.label, if (controlsMode == ControlsMode.NONE) HudColors.Amber else HudColors.Emerald)
                    }
                    Text(controlsDetail, color = HudColors.TextMuted, fontSize = 13.sp)
                }
            }
        }
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privileged Bridges", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    FishyPrimaryPillButton("Connect Root (su)", onClick = onConnectRoot, modifier = Modifier.fillMaxWidth())
                    FishyGhostPillButton("Connect Shizuku", onClick = onConnectShizuku, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Android 11+ Wireless Debugging", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Tap Start Pairing, open Wireless Debugging -> Pair device with pairing code, then submit the 6-digit code in the notification.",
                        color = HudColors.TextMuted,
                        fontSize = 12.sp
                    )
                    if (discoveredPairingPort != null || discoveredConnectPort != null) {
                        HudStatusPill("Ports: pair=${discoveredPairingPort ?: "-"} · connect=${discoveredConnectPort ?: "-"}", HudColors.Emerald)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyPrimaryPillButton(
                            if (isSearchingAdb) "Stop Pairing" else "Start Pairing",
                            onClick = if (isSearchingAdb) onStopAdbPairing else onStartAdbPairing,
                            modifier = Modifier.weight(1f)
                        )
                        FishyGhostPillButton("Dev Settings", onClick = onOpenWirelessDebugSettings, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = manualHost,
                            onValueChange = { manualHost = it },
                            label = { Text("Host") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = manualPort,
                            onValueChange = { manualPort = it.filter { c -> c.isDigit() } },
                            label = { Text("Port") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FishyGhostPillButton(
                        "Manual Connect",
                        onClick = {
                            val p = manualPort.toIntOrNull() ?: 0
                            if (p > 0) onManualAdbConnect(manualHost, p)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Control from Browser (LAN)", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        HudStatusPill(
                            if (remoteServerUrl != null) "Online" else "Off",
                            if (remoteServerUrl != null) HudColors.Emerald else HudColors.DotIdle
                        )
                    }
                    ToggleRow(
                        "Enable Local Web Remote",
                        "View live frames, tap previews, and Start/Stop clones from your PC browser on the same Wi-Fi.",
                        remoteServerUrl != null,
                        onToggleRemoteServer
                    )
                    if (remoteServerUrl != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(remoteServerUrl, color = HudColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            FishyGhostPillButton("Copy URL", onClick = { onCopyRemoteUrl(remoteServerUrl) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogsAndSystemSection(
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

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Updates & Diagnostics", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Check GitHub Releases, copy diagnostics, or save a fresh logcat (automatically deletes old logcats).",
                        color = HudColors.TextMuted,
                        fontSize = 12.sp
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FishyPrimaryPillButton("Check Updates", onClick = onCheckUpdates, modifier = Modifier.weight(1f))
                        FishyGhostPillButton("Copy Diagnostics", onClick = onCopyDiagnostics, modifier = Modifier.weight(1f))
                    }
                    FishyGhostPillButton("Save Logcat (Replaces Old)", onClick = onExportLogcat, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Activity Logs (${filtered.size}/100)", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                FishyGhostPillButton("Clear", onClick = onClearLogs)
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null }, label = { Text("All", fontSize = 11.sp) })
                FilterChip(selected = selectedFilter == LogEventType.SESSION, onClick = { selectedFilter = LogEventType.SESSION }, label = { Text("Session", fontSize = 11.sp) })
                FilterChip(selected = selectedFilter == LogEventType.RECOVERY, onClick = { selectedFilter = LogEventType.RECOVERY }, label = { Text("Recovery", fontSize = 11.sp) })
                FilterChip(selected = selectedFilter == LogEventType.FILES, onClick = { selectedFilter = LogEventType.FILES }, label = { Text("Files", fontSize = 11.sp) })
            }
        }

        items(filtered, key = { it.id }) { e ->
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        HudStatusPill("${e.type.label} · ${e.instanceLabel}", if (e.isError) HudColors.Crimson else HudColors.Emerald)
                        Text(fmt.format(Date(e.timestampMs)), color = HudColors.TextSubtle, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(e.message, color = HudColors.HeadingInk, fontSize = 12.sp)
                }
            }
        }
    }
}
