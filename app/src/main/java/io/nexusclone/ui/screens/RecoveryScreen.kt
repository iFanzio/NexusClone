package io.nexusclone.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.DiscordAlertConfig
import io.nexusclone.data.RecoveryConfig
import io.nexusclone.data.RecoveryTarget
import io.nexusclone.recovery.RobloxServerFinder
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill

/**
 * Automation Hub:
 *  - Sub-tab 0: Auto-Join & Disconnect OCR Recovery
 *  - Sub-tab 1: Interval Discord Live Reports & Webhooks
 */
@Composable
fun RecoveryScreen(
    clones: List<CloneInstance>,
    initialConfig: RecoveryConfig,
    initialDiscord: DiscordAlertConfig,
    onSaveConfig: (RecoveryConfig) -> Unit,
    onJoinAllRunningNow: () -> Unit,
    onSaveDiscord: (DiscordAlertConfig) -> Unit,
    onSendDiscordReport: (DiscordAlertConfig) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Auto-Join & Recovery, 1 = Discord Reports

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Automation", color = HudColors.HeadingInk, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("Auto-Join, OCR Recovery & Discord Reports", color = HudColors.TextMuted, fontSize = 12.sp)
                }
                HudStatusPill(
                    if (initialConfig.autoJoinOnLaunch || initialConfig.masterEnabled || initialDiscord.enabled) "Active" else "Off",
                    if (initialConfig.autoJoinOnLaunch || initialConfig.masterEnabled || initialDiscord.enabled) HudColors.Emerald else HudColors.DotIdle
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (subTab == 0) {
                    FishyPrimaryPillButton("Auto-Join & OCR", onClick = { subTab = 0 }, modifier = Modifier.weight(1f))
                    FishyGhostPillButton("Discord Reports", onClick = { subTab = 1 }, modifier = Modifier.weight(1f))
                } else {
                    FishyGhostPillButton("Auto-Join & OCR", onClick = { subTab = 0 }, modifier = Modifier.weight(1f))
                    FishyPrimaryPillButton("Discord Reports", onClick = { subTab = 1 }, modifier = Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(12.dp))

            if (subTab == 0) {
                AutoJoinAndRecoveryTab(
                    clones = clones,
                    initialConfig = initialConfig,
                    onSaveConfig = onSaveConfig,
                    onJoinAllRunningNow = onJoinAllRunningNow
                )
            } else {
                DiscordReportsTab(
                    initialDiscord = initialDiscord,
                    onSaveDiscord = onSaveDiscord,
                    onSendDiscordReport = onSendDiscordReport
                )
            }
        }
    }
}

@Composable
private fun AutoJoinAndRecoveryTab(
    clones: List<CloneInstance>,
    initialConfig: RecoveryConfig,
    onSaveConfig: (RecoveryConfig) -> Unit,
    onJoinAllRunningNow: () -> Unit
) {
    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    var delayText by remember(initialConfig) { mutableStateOf(initialConfig.autoJoinDelaySeconds.toString()) }
    var stallText by remember(initialConfig) { mutableStateOf(initialConfig.unchangedScreenMinutes.toString()) }
    var scheduleText by remember(initialConfig) { mutableStateOf(initialConfig.scheduledRestartMinutes.toString()) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Auto-Join Game on Launch", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    ToggleRow(
                        "Auto-Join when starting any clone",
                        "Automatically joins your PS link, Place ID, or Game URL after launch",
                        config.autoJoinOnLaunch
                    ) { config = config.copy(autoJoinOnLaunch = it) }

                    OutlinedTextField(
                        value = config.sharedFallbackTarget,
                        onValueChange = { config = config.copy(sharedFallbackTarget = it) },
                        label = { Text("Private Server link, Place ID, or Game URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = delayText,
                        onValueChange = {
                            delayText = it.filter(Char::isDigit)
                            config = config.copy(autoJoinDelaySeconds = delayText.toIntOrNull()?.coerceIn(2, 30) ?: 8)
                        },
                        label = { Text("Wait after launch before joining (sec)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyPrimaryPillButton("Save", onClick = { onSaveConfig(config) }, modifier = Modifier.weight(1f))
                        FishyGhostPillButton(
                            "Join Running Now",
                            onClick = {
                                onSaveConfig(config)
                                onJoinAllRunningNow()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Disconnect OCR & Freeze Recovery", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    ToggleRow("Enable Auto Recovery", "Monitors live sessions for disconnects, freezes, and scheduled restarts", config.masterEnabled) {
                        config = config.copy(masterEnabled = it)
                    }
                    ToggleRow("Disconnect OCR Detection", "Scans live previews for Roblox disconnect & Error Code popups", config.ocrDisconnectEnabled) {
                        config = config.copy(ocrDisconnectEnabled = it)
                    }
                    ToggleRow("Prolonged Unchanged-Screen", "Tries preview repair first, then restarts stalled instances", config.unchangedScreenEnabled) {
                        config = config.copy(unchangedScreenEnabled = it)
                    }
                    ToggleRow("Prefer Low-Player Public Servers", "Finds 0–1 player public servers (private links stay untouched)", config.preferLowPlayerPublicServers) {
                        config = config.copy(preferLowPlayerPublicServers = it)
                    }
                    ToggleRow("Network Recovery", "Rejoin selected instances after a network drop", config.networkRecoveryEnabled) {
                        config = config.copy(networkRecoveryEnabled = it)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stallText,
                            onValueChange = {
                                stallText = it.filter(Char::isDigit)
                                config = config.copy(unchangedScreenMinutes = stallText.toIntOrNull()?.coerceIn(1, 60) ?: 5)
                            },
                            label = { Text("Stall wait (min)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = scheduleText,
                            onValueChange = {
                                scheduleText = it.filter(Char::isDigit)
                                config = config.copy(scheduledRestartMinutes = scheduleText.toIntOrNull()?.coerceAtLeast(0) ?: 0)
                            },
                            label = { Text("Restart (min, 0=off)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    FishyPrimaryPillButton("Save Recovery Settings", onClick = { onSaveConfig(config) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Text("Per-Instance Targets", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        if (clones.isEmpty()) {
            item {
                Text("Clone an app on Dashboard first to configure per-instance targets.", color = HudColors.TextMuted, fontSize = 13.sp)
            }
        } else {
            items(clones, key = { it.instanceKey }) { inst ->
                val curTarget = config.targets[inst.instanceKey] ?: RecoveryTarget(inst.instanceKey)
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inst.displayLabel, color = HudColors.HeadingInk, fontWeight = FontWeight.SemiBold)
                                Text(inst.packageName, color = HudColors.TextSubtle, fontSize = 11.sp)
                            }
                            Switch(
                                checked = curTarget.enabled,
                                onCheckedChange = { enabled ->
                                    val updated = config.targets.toMutableMap()
                                    updated[inst.instanceKey] = curTarget.copy(enabled = enabled)
                                    config = config.copy(targets = updated)
                                }
                            )
                        }
                        OutlinedTextField(
                            value = curTarget.targetUrlOrPlaceId,
                            onValueChange = { txt ->
                                val updated = config.targets.toMutableMap()
                                updated[inst.instanceKey] = curTarget.copy(
                                    targetUrlOrPlaceId = txt,
                                    isPrivateServer = RobloxServerFinder.isPrivateServerLink(txt)
                                )
                                config = config.copy(targets = updated)
                            },
                            label = { Text("Override PS link, Place ID, or URL") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscordReportsTab(
    initialDiscord: DiscordAlertConfig,
    onSaveDiscord: (DiscordAlertConfig) -> Unit,
    onSendDiscordReport: (DiscordAlertConfig) -> Unit
) {
    var discord by remember(initialDiscord) { mutableStateOf(initialDiscord) }
    var newWebhookInput by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Interval Live Reports", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    ToggleRow("Enable Discord Reports", "Posts NEXUS CLONE 3D banner, CPU/RAM telemetry & client status", discord.enabled) {
                        discord = discord.copy(enabled = it)
                    }
                    ToggleRow("Attach Live Screenshot", "Stitches running Live previews into the Discord report embed", discord.includeScreenshot) {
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
internal fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = HudColors.TextSubtle, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
