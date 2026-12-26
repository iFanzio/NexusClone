package io.nexusclone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.RecoveryConfig
import io.nexusclone.data.RecoveryTarget
import io.nexusclone.recovery.RobloxServerFinder
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill

@Composable
fun RecoveryScreen(
    clones: List<CloneInstance>,
    initialConfig: RecoveryConfig,
    onSaveConfig: (RecoveryConfig) -> Unit,
    onJoinAllRunningNow: () -> Unit
) {
    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    var delayText by remember(initialConfig) { mutableStateOf(initialConfig.autoJoinDelaySeconds.toString()) }
    var stallText by remember(initialConfig) { mutableStateOf(initialConfig.unchangedScreenMinutes.toString()) }
    var scheduleText by remember(initialConfig) { mutableStateOf(initialConfig.scheduledRestartMinutes.toString()) }

    FishyBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Auto-Join & Recovery", color = HudColors.HeadingInk, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("Auto-join PS / Place ID on launch + OCR recovery", color = HudColors.TextMuted, fontSize = 12.sp)
                    }
                    HudStatusPill(
                        if (config.autoJoinOnLaunch || config.masterEnabled) "Active" else "Off",
                        if (config.autoJoinOnLaunch || config.masterEnabled) HudColors.Emerald else HudColors.DotIdle
                    )
                }
            }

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
                                delayText = it.filter { c -> c.isDigit() }
                                config = config.copy(autoJoinDelaySeconds = delayText.toIntOrNull()?.coerceIn(2, 30) ?: 8)
                            },
                            label = { Text("Wait after launch before joining (sec)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FishyPrimaryPillButton(
                                text = "Save",
                                onClick = { onSaveConfig(config) },
                                modifier = Modifier.weight(1f)
                            )
                            FishyGhostPillButton(
                                text = "Join Running Now",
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
                                    stallText = it.filter { c -> c.isDigit() }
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
                                    scheduleText = it.filter { c -> c.isDigit() }
                                    config = config.copy(scheduledRestartMinutes = scheduleText.toIntOrNull()?.coerceAtLeast(0) ?: 0)
                                },
                                label = { Text("Restart (min, 0=off)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = config.sharedFallbackTarget,
                            onValueChange = { config = config.copy(sharedFallbackTarget = it) },
                            label = { Text("Shared fallback Place ID / Game URL") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        FishyPrimaryPillButton(
                            text = "Save Recovery Settings",
                            onClick = { onSaveConfig(config) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Text("Per-Instance Rejoin Targets", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            if (clones.isEmpty()) {
                item {
                    Text("Clone an app on Dashboard first to configure its rejoin target.", color = HudColors.TextMuted, fontSize = 13.sp)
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
                                label = { Text("Place ID, game URL, or private server link") },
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
