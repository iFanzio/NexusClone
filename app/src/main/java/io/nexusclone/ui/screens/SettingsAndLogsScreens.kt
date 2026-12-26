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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.CustomDisplayConfig
import io.nexusclone.data.DiscordAlertConfig
import io.nexusclone.data.DisplayPreset
import io.nexusclone.data.LogEventType
import io.nexusclone.data.ThemeMode
import io.nexusclone.data.ThemePalette
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.ui.theme.resolveTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    themePalette: ThemePalette,
    displayPreset: DisplayPreset,
    customDisplayConfig: CustomDisplayConfig,
    foregroundFallback: Boolean,
    hideRoot: Boolean,
    disableFlagSecure: Boolean,
    daemonEnabled: Boolean,
    gmsEnabled: Boolean,
    controlsMode: ControlsMode,
    controlsDetail: String,
    discoveredPairingPort: Int?,
    discoveredConnectPort: Int?,
    isSearchingAdb: Boolean,
    logs: List<ActivityLogEntry>,
    discordConfig: DiscordAlertConfig,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemePalette: (ThemePalette) -> Unit,
    onSelectPreset: (DisplayPreset) -> Unit,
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
    onRequestBatteryOptimization: () -> Unit,
    onSaveDiscord: (DiscordAlertConfig) -> Unit,
    onTestDiscord: (DiscordAlertConfig) -> Unit,
    onClearLogs: () -> Unit,
    onCopyDiagnostics: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    var section by remember { mutableIntStateOf(0) } // 0=Appearance, 1=Engine, 2=Controls, 3=Webhooks

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text("Settings", color = HudColors.HeadingInk, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Themes, Display Presets, Controls & Live Webhooks", color = HudColors.TextMuted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Appearance", "Engine", "Controls", "Webhooks").forEachIndexed { idx, title ->
                    if (section == idx) {
                        FishyPrimaryPillButton(title, onClick = { section = idx })
                    } else {
                        FishyGhostPillButton(title, onClick = { section = idx })
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (section) {
                0 -> AppearanceSection(
                    themeMode = themeMode,
                    themePalette = themePalette,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectThemePalette = onSelectThemePalette
                )
                1 -> EngineSettingsSection(
                    displayPreset = displayPreset,
                    customDisplayConfig = customDisplayConfig,
                    foregroundFallback = foregroundFallback,
                    hideRoot = hideRoot,
                    disableFlagSecure = disableFlagSecure,
                    daemonEnabled = daemonEnabled,
                    gmsEnabled = gmsEnabled,
                    onSelectPreset = onSelectPreset,
                    onSaveCustomDisplay = onSaveCustomDisplay,
                    onToggleForegroundFallback = onToggleForegroundFallback,
                    onToggleHideRoot = onToggleHideRoot,
                    onToggleDisableFlagSecure = onToggleDisableFlagSecure,
                    onToggleDaemon = onToggleDaemon,
                    onToggleGms = onToggleGms,
                    onRequestAllFilesAccess = onRequestAllFilesAccess,
                    onRequestBatteryOptimization = onRequestBatteryOptimization,
                    onCopyDiagnostics = onCopyDiagnostics,
                    onCheckUpdates = onCheckUpdates
                )
                2 -> ControlsSetupSection(
                    controlsMode = controlsMode,
                    controlsDetail = controlsDetail,
                    discoveredPairingPort = discoveredPairingPort,
                    discoveredConnectPort = discoveredConnectPort,
                    isSearchingAdb = isSearchingAdb,
                    onConnectShizuku = onConnectShizuku,
                    onConnectRoot = onConnectRoot,
                    onStartAdbPairing = onStartAdbPairing,
                    onStopAdbPairing = onStopAdbPairing,
                    onManualAdbConnect = onManualAdbConnect,
                    onOpenWirelessDebugSettings = onOpenWirelessDebugSettings
                )
                else -> LogsAndDiscordSection(
                    logs = logs,
                    initialDiscord = discordConfig,
                    onSaveDiscord = onSaveDiscord,
                    onTestDiscord = onTestDiscord,
                    onClearLogs = onClearLogs
                )
            }
        }
    }
}

@Composable
private fun AppearanceSection(
    themeMode: ThemeMode,
    themePalette: ThemePalette,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemePalette: (ThemePalette) -> Unit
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
    customDisplayConfig: CustomDisplayConfig,
    foregroundFallback: Boolean,
    hideRoot: Boolean,
    disableFlagSecure: Boolean,
    daemonEnabled: Boolean,
    gmsEnabled: Boolean,
    onSelectPreset: (DisplayPreset) -> Unit,
    onSaveCustomDisplay: (CustomDisplayConfig) -> Unit,
    onToggleForegroundFallback: (Boolean) -> Unit,
    onToggleHideRoot: (Boolean) -> Unit,
    onToggleDisableFlagSecure: (Boolean) -> Unit,
    onToggleDaemon: (Boolean) -> Unit,
    onToggleGms: (Boolean) -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onCopyDiagnostics: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    var wText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.width.toString()) }
    var hText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.height.toString()) }
    var dpiText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.dpi.toString()) }
    var fpsText by remember(customDisplayConfig) { mutableStateOf(customDisplayConfig.fps.toString()) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Live Display Preset", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    DisplayPreset.entries.forEach { preset ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (preset == DisplayPreset.CUSTOM) {
                                    "Custom (${customDisplayConfig.width}×${customDisplayConfig.height} · ${customDisplayConfig.fps} FPS)"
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
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = dpiText,
                                onValueChange = { dpiText = it.filter(Char::isDigit) },
                                label = { Text("DPI") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = fpsText,
                                onValueChange = { fpsText = it.filter(Char::isDigit) },
                                label = { Text("FPS (1-30)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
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
                                        fps = fpsText.toIntOrNull()?.coerceIn(1, 30) ?: 10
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
                    Text("Virtual Engine", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FishyGhostPillButton("Copy Diagnostics", onClick = onCopyDiagnostics, modifier = Modifier.weight(1f))
                FishyPrimaryPillButton("Check Updates", onClick = onCheckUpdates, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ControlsSetupSection(
    controlsMode: ControlsMode,
    controlsDetail: String,
    discoveredPairingPort: Int?,
    discoveredConnectPort: Int?,
    isSearchingAdb: Boolean,
    onConnectShizuku: () -> Unit,
    onConnectRoot: () -> Unit,
    onStartAdbPairing: () -> Unit,
    onStopAdbPairing: () -> Unit,
    onManualAdbConnect: (String, Int) -> Unit,
    onOpenWirelessDebugSettings: () -> Unit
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
    }
}

@Composable
private fun LogsAndDiscordSection(
    logs: List<ActivityLogEntry>,
    initialDiscord: DiscordAlertConfig,
    onSaveDiscord: (DiscordAlertConfig) -> Unit,
    onTestDiscord: (DiscordAlertConfig) -> Unit,
    onClearLogs: () -> Unit
) {
    var discord by remember(initialDiscord) { mutableStateOf(initialDiscord) }
    var newWebhookInput by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<LogEventType?>(null) }
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    val filtered = remember(logs, selectedFilter) {
        if (selectedFilter == null) logs else logs.filter { it.type == selectedFilter }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Discord Live Reports & Webhooks", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    ToggleRow("Enable Discord Reports", "Sends NexusClone banner + CPU/RAM telemetry + active clients", discord.enabled) {
                        discord = discord.copy(enabled = it)
                    }
                    ToggleRow("Attach Live Screenshot", "Stitches running Live previews into the Discord embed", discord.includeScreenshot) {
                        discord = discord.copy(includeScreenshot = it)
                    }

                    Text("Report Interval", color = HudColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                onTestDiscord(resolved)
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
