package io.nexusclone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.ActivityLogEntry
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.DiscordAlertConfig
import io.nexusclone.data.DisplayPreset
import io.nexusclone.data.LogEventType
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    displayPreset: DisplayPreset,
    foregroundFallback: Boolean,
    hideRoot: Boolean,
    disableFlagSecure: Boolean,
    daemonEnabled: Boolean,
    controlsMode: ControlsMode,
    controlsDetail: String,
    discoveredPairingPort: Int?,
    discoveredConnectPort: Int?,
    isSearchingAdb: Boolean,
    logs: List<ActivityLogEntry>,
    discordConfig: DiscordAlertConfig,
    onSelectPreset: (DisplayPreset) -> Unit,
    onToggleForegroundFallback: (Boolean) -> Unit,
    onToggleHideRoot: (Boolean) -> Unit,
    onToggleDisableFlagSecure: (Boolean) -> Unit,
    onToggleDaemon: (Boolean) -> Unit,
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
    var section by remember { mutableStateOf(0) } // 0 = Engine, 1 = Controls, 2 = Logs & Discord

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HudColors.BgDeep)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            "SETTINGS · CONTROLS · LOGS",
            color = HudColors.Cyan,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace
        )
        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ENGINE", "CONTROLS", "LOGS / DISCORD").forEachIndexed { idx, title ->
                Button(
                    onClick = { section = idx },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (section == idx) HudColors.Cyan else HudColors.SurfaceElevated,
                        contentColor = if (section == idx) Color(0xFF04121A) else HudColors.TextPrimary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) { Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
        }

        Spacer(Modifier.height(10.dp))

        when (section) {
            0 -> EngineSettingsSection(
                displayPreset = displayPreset,
                foregroundFallback = foregroundFallback,
                hideRoot = hideRoot,
                disableFlagSecure = disableFlagSecure,
                daemonEnabled = daemonEnabled,
                onSelectPreset = onSelectPreset,
                onToggleForegroundFallback = onToggleForegroundFallback,
                onToggleHideRoot = onToggleHideRoot,
                onToggleDisableFlagSecure = onToggleDisableFlagSecure,
                onToggleDaemon = onToggleDaemon,
                onRequestBatteryOptimization = onRequestBatteryOptimization,
                onCopyDiagnostics = onCopyDiagnostics,
                onCheckUpdates = onCheckUpdates
            )
            1 -> ControlsSetupSection(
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

@Composable
private fun EngineSettingsSection(
    displayPreset: DisplayPreset,
    foregroundFallback: Boolean,
    hideRoot: Boolean,
    disableFlagSecure: Boolean,
    daemonEnabled: Boolean,
    onSelectPreset: (DisplayPreset) -> Unit,
    onToggleForegroundFallback: (Boolean) -> Unit,
    onToggleHideRoot: (Boolean) -> Unit,
    onToggleDisableFlagSecure: (Boolean) -> Unit,
    onToggleDaemon: (Boolean) -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onCopyDiagnostics: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LIVE DISPLAY RESOLUTION & FPS", color = HudColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    DisplayPreset.entries.forEach { preset ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(preset.label, color = HudColors.TextPrimary, fontSize = 13.sp)
                            FilterChip(
                                selected = displayPreset == preset,
                                onClick = { onSelectPreset(preset) },
                                label = { Text(if (displayPreset == preset) "ACTIVE" else "SELECT", fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        }
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VIRTUAL ENGINE OPTIONS", color = HudColors.Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    ToggleRow("Open without Live preview", "Foreground fallback when secondary displays are unsupported", foregroundFallback, onToggleForegroundFallback)
                    ToggleRow("Hide Root inside Clones", "Mask su/Magisk traces from virtualized apps", hideRoot, onToggleHideRoot)
                    ToggleRow("Disable FLAG_SECURE", "Allow live preview capture of protected surfaces", disableFlagSecure, onToggleDisableFlagSecure)
                    ToggleRow("Persistent Daemon Service", "Keep virtual engine process alive in background", daemonEnabled, onToggleDaemon)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onRequestBatteryOptimization, modifier = Modifier.weight(1f)) {
                    Text("IGNORE BATTERY OPT", fontSize = 11.sp)
                }
                OutlinedButton(onClick = onCopyDiagnostics, modifier = Modifier.weight(1f)) {
                    Text("COPY DIAGNOSTICS", fontSize = 11.sp)
                }
            }
        }
        item {
            Button(
                onClick = onCheckUpdates,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = HudColors.Cyan, contentColor = Color(0xFF04121A)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("CHECK FOR GITHUB UPDATES", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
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

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            HudCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (controlsMode == ControlsMode.NONE) HudColors.Amber else HudColors.Emerald
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("STATUS", color = HudColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        HudStatusPill(controlsMode.label.uppercase(), if (controlsMode == ControlsMode.NONE) HudColors.Amber else HudColors.Emerald)
                    }
                    Text(controlsDetail, color = HudColors.TextPrimary, fontSize = 13.sp)
                }
            }
        }
        item {
            HudCard(modifier = Modifier.fillMaxWidth(), accentColor = HudColors.Cyan) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ONE-TAP PRIVILEGED BRIDGES", color = HudColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Button(
                        onClick = onConnectShizuku,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = HudColors.Cyan, contentColor = Color(0xFF04121A))
                    ) { Text("CONNECT SHIZUKU (RECOMMENDED)", fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = onConnectRoot, modifier = Modifier.fillMaxWidth()) {
                        Text("CONNECT ROOT (SU)")
                    }
                }
            }
        }
        item {
            HudCard(modifier = Modifier.fillMaxWidth(), accentColor = HudColors.Violet) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ANDROID 11+ WIRELESS DEBUGGING PAIRING", color = HudColors.Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text(
                        "Tap Start Pairing, open Wireless Debugging -> Pair device with pairing code, then expand the NexusClone notification to submit the 6-digit code.",
                        color = HudColors.TextMuted,
                        fontSize = 11.sp
                    )
                    if (discoveredPairingPort != null || discoveredConnectPort != null) {
                        Text(
                            "Discovered: pairing=${discoveredPairingPort ?: "-"} · connect=${discoveredConnectPort ?: "-"}",
                            color = HudColors.Emerald,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = if (isSearchingAdb) onStopAdbPairing else onStartAdbPairing,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = HudColors.Violet)
                        ) { Text(if (isSearchingAdb) "STOP PAIRING" else "START PAIRING") }
                        OutlinedButton(onClick = onOpenWirelessDebugSettings, modifier = Modifier.weight(1f)) {
                            Text("DEV SETTINGS")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = manualHost,
                            onValueChange = { manualHost = it },
                            label = { Text("Host") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = manualPort,
                            onValueChange = { manualPort = it.filter { c -> c.isDigit() } },
                            label = { Text("Port") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val p = manualPort.toIntOrNull() ?: 0
                            if (p > 0) onManualAdbConnect(manualHost, p)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("MANUAL CONNECT") }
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

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth(), accentColor = HudColors.Violet) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DISCORD WEBHOOK ALERTS", color = HudColors.Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    ToggleRow("Enable Discord Alerts", "Best-effort embeds for session, OCR, and recovery events", discord.enabled) {
                        discord = discord.copy(enabled = it)
                    }
                    OutlinedTextField(
                        value = newWebhookInput,
                        onValueChange = { newWebhookInput = it },
                        label = {
                            Text(if (discord.webhookUrl.isNotBlank()) "Webhook saved (leave blank to keep)" else "Paste Discord Webhook URL")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = discord.deviceNickname,
                        onValueChange = { discord = discord.copy(deviceNickname = it) },
                        label = { Text("Device nickname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val resolved = discord.copy(
                                    webhookUrl = newWebhookInput.ifBlank { discord.webhookUrl }
                                )
                                discord = resolved
                                newWebhookInput = ""
                                onSaveDiscord(resolved)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = HudColors.Cyan, contentColor = Color(0xFF04121A))
                        ) { Text("SAVE", fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = {
                                val resolved = discord.copy(
                                    webhookUrl = newWebhookInput.ifBlank { discord.webhookUrl }
                                )
                                discord = resolved
                                onSaveDiscord(resolved)
                                onTestDiscord(resolved)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("SEND TEST") }
                        OutlinedButton(
                            onClick = {
                                discord = discord.copy(webhookUrl = "", enabled = false)
                                newWebhookInput = ""
                                onSaveDiscord(discord)
                            }
                        ) { Text("REMOVE", color = HudColors.Crimson, fontSize = 11.sp) }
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
                Text("ACTIVITY LOGS (${filtered.size}/100)", color = HudColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                OutlinedButton(onClick = onClearLogs, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                    Text("CLEAR", fontSize = 10.sp)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null }, label = { Text("ALL", fontSize = 10.sp) })
                FilterChip(selected = selectedFilter == LogEventType.SESSION, onClick = { selectedFilter = LogEventType.SESSION }, label = { Text("SESSION", fontSize = 10.sp) })
                FilterChip(selected = selectedFilter == LogEventType.RECOVERY, onClick = { selectedFilter = LogEventType.RECOVERY }, label = { Text("RECOVERY", fontSize = 10.sp) })
                FilterChip(selected = selectedFilter == LogEventType.OCR, onClick = { selectedFilter = LogEventType.OCR }, label = { Text("OCR", fontSize = 10.sp) })
            }
        }

        items(filtered, key = { it.id }) { e ->
            HudCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (e.isError) HudColors.Crimson else HudColors.BorderSubtle
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "[${e.type.label}] ${e.instanceLabel}",
                            color = if (e.isError) HudColors.Crimson else HudColors.Cyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(fmt.format(Date(e.timestampMs)), color = HudColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(e.message, color = HudColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }
    }
}
