package io.nexusclone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.ActivityLogEntry
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.LiveSessionState
import io.nexusclone.data.RamTrimLevel
import io.nexusclone.data.SessionLightMode
import io.nexusclone.data.SystemTelemetrySnapshot
import io.nexusclone.engine.SystemTelemetry
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.ui.theme.NexusDashedSlotCard
import io.nexusclone.ui.theme.NexusIconBadge
import io.nexusclone.ui.theme.NexusTagBadge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Axiom-inspired Overview dashboard tailored for NexusClone:
 * 2-col summary cards (Device & Sessions), Live System Telemetry card, Quick Actions, and Activity Log.
 */
@Composable
fun OverviewScreen(
    clones: List<CloneInstance>,
    sessions: Map<String, LiveSessionState>,
    telemetry: SystemTelemetrySnapshot,
    controlsMode: ControlsMode,
    remoteServerUrl: String?,
    logs: List<ActivityLogEntry>,
    onOpenSessions: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenControls: () -> Unit,
    onStartAll: () -> Unit,
    onStopAll: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("h:mm a", Locale.US) }
    val onlineCount = sessions.size
    val offlineCount = (clones.size - onlineCount).coerceAtLeast(0)
    val headlessCount = sessions.values.count { it.isHeadlessActive }

    FishyBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            // Top 2-Column Summary Row (Device + Sessions)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HudCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenControls)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NexusIconBadge(Icons.Default.Devices, if (controlsMode == ControlsMode.NONE) HudColors.Crimson else HudColors.Emerald)
                                Text("Device", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                if (controlsMode == ControlsMode.NONE) "Offline" else controlsMode.label,
                                color = if (controlsMode == ControlsMode.NONE) HudColors.Crimson else HudColors.Emerald,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (remoteServerUrl != null) "Web Remote ON" else "Up ${SystemTelemetry.formatDuration(telemetry.uptimeMs)}",
                                color = HudColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    HudCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenSessions)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NexusIconBadge(Icons.Default.Tv, HudColors.Cyan)
                                Text("Sessions", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "$onlineCount / ${clones.size}",
                                color = HudColors.HeadingInk,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (headlessCount > 0) "$headlessCount headless · $offlineCount offline" else "$onlineCount online · $offlineCount offline",
                                color = HudColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Live Device Telemetry & Quick Actions Card
            item {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Workspace telemetry", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            HudStatusPill("Live · ${telemetry.cpuCores} cores", HudColors.Emerald)
                        }

                        // CPU Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("CPU Load", color = HudColors.TextMuted, fontSize = 11.sp)
                                Text("${telemetry.cpuPercent}%", color = HudColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (telemetry.cpuPercent / 100f).coerceIn(0f, 1f) },
                                color = HudColors.Cyan,
                                trackColor = HudColors.tokens.inputBg,
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp))
                            )
                        }

                        // RAM Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Memory", color = HudColors.TextMuted, fontSize = 11.sp)
                                Text(
                                    String.format(Locale.US, "%.1f / %.1f GB (%d%%)", telemetry.usedRamGb, telemetry.totalRamGb, telemetry.ramPercent),
                                    color = HudColors.Amber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (telemetry.ramPercent / 100f).coerceIn(0f, 1f) },
                                color = HudColors.Amber,
                                trackColor = HudColors.tokens.inputBg,
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp))
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FishyPrimaryPillButton(
                                text = "Start All",
                                onClick = onStartAll,
                                modifier = Modifier.weight(1f),
                                leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = HudColors.OnPrimary, modifier = Modifier.size(14.dp)) }
                            )
                            FishyGhostPillButton(
                                text = "Stop All",
                                textColor = HudColors.Crimson,
                                onClick = onStopAll,
                                modifier = Modifier.weight(1f),
                                leadingIcon = { Icon(Icons.Default.Stop, null, tint = HudColors.Crimson, modifier = Modifier.size(14.dp)) }
                            )
                            FishyGhostPillButton(
                                text = "Library",
                                onClick = onOpenLibrary,
                                modifier = Modifier.weight(0.9f)
                            )
                        }
                    }
                }
            }

            // Recent Activity Log Card
            item {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Activity log", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        val recent = logs.take(8)
                        if (recent.isEmpty()) {
                            Text("No recent events yet.", color = HudColors.TextSubtle, fontSize = 12.sp)
                        } else {
                            recent.forEachIndexed { idx, entry ->
                                if (idx > 0) HorizontalDivider(color = HudColors.BorderSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            entry.message,
                                            color = if (entry.isError) HudColors.Crimson else HudColors.TextPrimary,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(entry.instanceLabel, color = HudColors.TextSubtle, fontSize = 10.sp)
                                    }
                                    Text(fmt.format(Date(entry.timestampMs)), color = HudColors.TextSubtle, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class BuiltInSessionPreset(
    val id: String,
    val name: String,
    val badge: String,
    val mode: SessionLightMode,
    val ramTrim: RamTrimLevel,
    val fps: Int,
    val headless: Boolean,
    val description: String
)

/**
 * Axiom-inspired Session Presets screen:
 * 1-tap presets (`Ultralight AFK`, `Balanced Farm`, `Smooth Active`) + dashed custom slot card.
 */
@Composable
fun PresetsScreen(
    activeDefaultMode: SessionLightMode,
    globalHeadless: Boolean,
    globalRamTrim: RamTrimLevel,
    runningCount: Int,
    onApplyPresetGlobal: (BuiltInSessionPreset) -> Unit
) {
    val presets = remember {
        listOf(
            BuiltInSessionPreset(
                id = "ultralight_afk",
                name = "Ultralight AFK",
                badge = "Max Clones",
                mode = SessionLightMode.ULTRALIGHT,
                ramTrim = RamTrimLevel.MAXIMUM,
                fps = 10,
                headless = true,
                description = "Headless ON + Ultralight FastFlags + Maximum RAM trim (280 MB) + 10 FPS cap."
            ),
            BuiltInSessionPreset(
                id = "balanced_farm",
                name = "Light Farm",
                badge = "Recommended",
                mode = SessionLightMode.LIGHT,
                ramTrim = RamTrimLevel.AGGRESSIVE,
                fps = 15,
                headless = false,
                description = "Light FastFlags (no shadows/post-FX) + Aggressive RAM trim (420 MB) + 15 FPS cap."
            ),
            BuiltInSessionPreset(
                id = "smooth_play",
                name = "Smooth",
                badge = "Active Play",
                mode = SessionLightMode.DEFAULT,
                ramTrim = RamTrimLevel.BALANCED,
                fps = 30,
                headless = false,
                description = "Standard Roblox visuals + Balanced RAM trim (600 MB) + 30 FPS cap."
            )
        )
    }

    FishyBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            item {
                Text(
                    "Apply a tuned performance profile to all $runningCount running session(s) and set it as default for new clones.",
                    color = HudColors.TextMuted,
                    fontSize = 12.sp
                )
            }

            items(presets, key = { it.id }) { preset ->
                val isCurrent = activeDefaultMode == preset.mode && globalHeadless == preset.headless && globalRamTrim == preset.ramTrim
                HudCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = if (isCurrent) HudColors.Emerald else HudColors.BorderSubtle
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                NexusIconBadge(
                                    icon = when (preset.mode) {
                                        SessionLightMode.ULTRALIGHT -> Icons.Default.Bolt
                                        SessionLightMode.LIGHT -> Icons.Default.Speed
                                        SessionLightMode.DEFAULT -> Icons.Default.Tune
                                    },
                                    tint = if (preset.headless) HudColors.Amber else HudColors.Emerald
                                )
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(preset.name, color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        NexusTagBadge(preset.badge, if (isCurrent) HudColors.Emerald else HudColors.Cyan)
                                    }
                                    Text(preset.description, color = HudColors.TextMuted, fontSize = 11.sp)
                                }
                            }
                        }

                        // Key-Value summary strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PresetKv("RAM", preset.ramTrim.label.substringBefore(" "))
                            PresetKv("FPS", "${preset.fps}")
                            PresetKv("Mode", preset.mode.label)
                            PresetKv("Headless", if (preset.headless) "On" else "Off")
                        }

                        if (isCurrent) {
                            FishyGhostPillButton(
                                text = "Active Default · Re-apply to All",
                                onClick = { onApplyPresetGlobal(preset) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            FishyPrimaryPillButton(
                                text = "Apply Preset to All Sessions",
                                onClick = { onApplyPresetGlobal(preset) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                NexusDashedSlotCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Custom Per-Session Tuning", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Open any running session → Manage session to customize Headless, FastFlags, RAM Trim, or CPU cores and save to all.",
                            color = HudColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetKv(k: String, v: String) {
    Column {
        Text(k, color = HudColors.TextSubtle, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Text(v, color = HudColors.HeadingInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
