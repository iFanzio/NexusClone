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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.RecoveryConfig
import io.nexusclone.data.RecoveryTarget
import io.nexusclone.recovery.RobloxServerFinder
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill

@Composable
fun RecoveryScreen(
    clones: List<CloneInstance>,
    initialConfig: RecoveryConfig,
    onSaveConfig: (RecoveryConfig) -> Unit
) {
    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    var stallText by remember(initialConfig) { mutableStateOf(initialConfig.unchangedScreenMinutes.toString()) }
    var scheduleText by remember(initialConfig) { mutableStateOf(initialConfig.scheduledRestartMinutes.toString()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HudColors.BgDeep)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "AUTO RECOVERY & OCR",
                    color = HudColors.Cyan,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                HudStatusPill(
                    if (config.masterEnabled) "ARMED" else "OFF",
                    if (config.masterEnabled) HudColors.Emerald else HudColors.TextMuted
                )
            }
        }

        item {
            HudCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (config.masterEnabled) HudColors.Cyan else HudColors.BorderSubtle
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleRow(
                        title = "Enable Auto Recovery",
                        subtitle = "Monitors live sessions for disconnects, stalls, and scheduled restarts",
                        checked = config.masterEnabled,
                        onCheckedChange = { config = config.copy(masterEnabled = it) }
                    )
                    ToggleRow(
                        title = "Disconnect OCR Detection",
                        subtitle = "Scans live previews for Roblox disconnect & Error Code dialogs",
                        checked = config.ocrDisconnectEnabled,
                        onCheckedChange = { config = config.copy(ocrDisconnectEnabled = it) }
                    )
                    ToggleRow(
                        title = "Prolonged Unchanged-Screen Recovery",
                        subtitle = "Tries preview repair first, then restarts stalled instances",
                        checked = config.unchangedScreenEnabled,
                        onCheckedChange = { config = config.copy(unchangedScreenEnabled = it) }
                    )
                    ToggleRow(
                        title = "Prefer Low-Player Public Servers",
                        subtitle = "Looks for 0–1 player public servers (private server invites stay untouched)",
                        checked = config.preferLowPlayerPublicServers,
                        onCheckedChange = { config = config.copy(preferLowPlayerPublicServers = it) }
                    )
                    ToggleRow(
                        title = "Network Recovery",
                        subtitle = "Automatically rejoin selected instances after network drop",
                        checked = config.networkRecoveryEnabled,
                        onCheckedChange = { config = config.copy(networkRecoveryEnabled = it) }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stallText,
                            onValueChange = {
                                stallText = it.filter { c -> c.isDigit() }
                                config = config.copy(unchangedScreenMinutes = stallText.toIntOrNull()?.coerceIn(1, 60) ?: 5)
                            },
                            label = { Text("Stall wait (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = scheduleText,
                            onValueChange = {
                                scheduleText = it.filter { c -> c.isDigit() }
                                config = config.copy(scheduledRestartMinutes = scheduleText.toIntOrNull()?.coerceAtLeast(0) ?: 0)
                            },
                            label = { Text("Restart every (min, 0=off)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = config.sharedFallbackTarget,
                        onValueChange = { config = config.copy(sharedFallbackTarget = it) },
                        label = { Text("Shared fallback Place ID / Game link") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onSaveConfig(config) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = HudColors.Cyan, contentColor = Color(0xFF04121A)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("SAVE RECOVERY SETTINGS", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        item {
            Text(
                "PER-INSTANCE REJOIN TARGETS",
                color = HudColors.Violet,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        if (clones.isEmpty()) {
            item {
                Text("Clone an app on Dashboard first to configure its rejoin target.", color = HudColors.TextMuted, fontSize = 12.sp)
            }
        } else {
            items(clones, key = { it.instanceKey }) { inst ->
                val curTarget = config.targets[inst.instanceKey] ?: RecoveryTarget(inst.instanceKey)
                HudCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = if (curTarget.enabled) HudColors.Emerald else HudColors.BorderSubtle
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inst.displayLabel, color = HudColors.TextPrimary, fontWeight = FontWeight.Bold)
                                Text(inst.packageName, color = HudColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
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
                            modifier = Modifier.fillMaxWidth()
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
            Text(title, color = HudColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = HudColors.TextMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
