package io.nexusclone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.CpuLimitLevel
import io.nexusclone.data.LiveSessionState
import io.nexusclone.data.RamTrimLevel
import io.nexusclone.data.RecoveryConfig
import io.nexusclone.data.SessionLightMode
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.SystemTelemetry
import io.nexusclone.ui.theme.AxiomPillChip
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.ui.theme.NexusRichSettingCard
import io.nexusclone.ui.theme.NexusSegmentedControl
import io.nexusclone.ui.theme.NexusSlidingTabs
import io.nexusclone.ui.theme.NexusTagBadge
import io.nexusclone.ui.theme.NexusToggle
import io.nexusclone.ui.theme.NexusUnitNumberInput
import io.nexusclone.ui.theme.NexusUnsavedChangesBar
import io.nexusclone.ui.theme.nexusChipColors

/**
 * Exact Axiom `Manage session` page ("Settings that keep a session light"):
 * Top bar (<- Sessions | Full View | Restart | Stop)
 * Telemetry header card (Session Name, Online/Headless pill, Mode pill, 4-metric grid)
 * 3 clean tabs: Performance | Automation | Controls
 */
@Composable
fun AxiomManageSessionView(
    session: LiveSessionState,
    recoveryConfig: RecoveryConfig,
    onBack: () -> Unit,
    onOpenFullView: () -> Unit,
    onRetryPreview: () -> Unit,
    onJoinTarget: () -> Unit,
    onToggleAutoRejoin: (Boolean) -> Unit,
    onEditGameTarget: () -> Unit,
    onStop: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=Essentials, 1=Graphics, 2=CPU, 3=Automation, 4=Controls
    var showKeyboard by remember { mutableStateOf(false) }
    var changesExpanded by remember { mutableStateOf(false) }
    var ramAdvanced by remember { mutableStateOf(false) }
    var headlessAdvanced by remember { mutableStateOf(false) }
    var resScaleIdx by remember { mutableIntStateOf(0) } // 0=100%, 1=75%, 2=50%, 3=25%
    var confirmFboDialog by remember { mutableStateOf(false) }
    var fboEnabled by remember { mutableStateOf(false) }

    // Staged draft state for sticky Unsaved Changes bar
    var draftHeadless by remember(session.instanceKey, session.headlessEnabled) { mutableStateOf(session.headlessEnabled) }
    var draftMode by remember(session.instanceKey, session.lightMode) { mutableStateOf(session.lightMode) }
    var draftRamTrim by remember(session.instanceKey, session.ramTrimLevel) { mutableStateOf(session.ramTrimLevel) }
    var draftFps by remember(session.instanceKey, session.fpsLimit) { mutableStateOf(session.fpsLimit.toString()) }
    var draftCpu by remember(session.instanceKey, session.cpuLimit) { mutableStateOf(session.cpuLimit) }
    var draftMute by remember(session.instanceKey, session.muteAudio) { mutableStateOf(session.muteAudio) }

    val draftFpsInt = draftFps.toIntOrNull()?.coerceIn(5, 60) ?: session.fpsLimit
    val unsavedCount = listOf(
        draftHeadless != session.headlessEnabled,
        draftMode != session.lightMode,
        draftRamTrim != session.ramTrimLevel,
        draftFpsInt != session.fpsLimit,
        draftCpu != session.cpuLimit,
        draftMute != session.muteAudio
    ).count { it }

    val modifiedFromDefault = buildList {
        if (draftRamTrim != RamTrimLevel.OFF) add("RAM trimming" to draftRamTrim.label.substringBefore(" "))
        if (draftFpsInt != 30) add("FPS limit" to "$draftFpsInt FPS")
        if (draftMode != SessionLightMode.DEFAULT) add("Fast flags" to draftMode.label)
        if (draftHeadless) add("Headless" to "On · 20s")
        if (draftCpu != CpuLimitLevel.OFF) add("CPU priority" to draftCpu.label)
        if (draftMute) add("Audio" to "Muted")
    }

    FishyBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Axiom Manage Session Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HudColors.NavBg)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, "Back to Sessions", tint = HudColors.HeadingInk)
                        }
                        Text(
                            "Sessions",
                            color = HudColors.TextMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable(onClick = onBack)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        FishyGhostPillButton(text = "Restart", onClick = onRetryPreview)
                        FishyGhostPillButton(text = "Stop", textColor = HudColors.Crimson, onClick = onStop)
                    }
                }
                HorizontalDivider(color = HudColors.BorderSubtle)

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = if (unsavedCount > 0) 110.dp else 32.dp)
                ) {
                    // Telemetry Header Card
                    item {
                        HudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            session.label,
                                            color = HudColors.HeadingInk,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            HudStatusPill(
                                                text = if (session.isHeadlessActive) "Headless" else session.instanceStatus.label,
                                                color = if (session.isHeadlessActive) HudColors.Amber else HudColors.Emerald
                                            )
                                            NexusTagBadge(draftMode.label, HudColors.Cyan)
                                        }
                                    }
                                    FishyPrimaryPillButton(
                                        text = "Full View",
                                        onClick = {
                                            LiveDisplayManager.wakeFromHeadless(session.instanceKey)
                                            onOpenFullView()
                                        },
                                        leadingIcon = { Icon(Icons.Default.Fullscreen, null, tint = HudColors.OnPrimary, modifier = Modifier.size(14.dp)) }
                                    )
                                }

                                HorizontalDivider(color = HudColors.BorderSubtle)

                                // 4-Metric Telemetry Strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MetricCell("RAM", if (session.memoryMb > 0) "${session.memoryMb} MB" else "—", HudColors.Amber)
                                    MetricCell("FPS CAP", if (session.isHeadlessActive) "Headless" else "${session.fpsLimit} FPS", HudColors.Emerald)
                                    MetricCell("UPTIME", SystemTelemetry.formatDuration(System.currentTimeMillis() - session.startedAtMs), HudColors.Cyan)
                                    MetricCell("RESTARTS", "${session.restartCount}", HudColors.HeadingInk)
                                }

                                var appliedMsg by remember { mutableStateOf<String?>(null) }
                                FishyGhostPillButton(
                                    text = appliedMsg ?: "Apply These Settings to All Sessions",
                                    onClick = {
                                        val n = LiveDisplayManager.applyPerformancePresetToAll(context, session.instanceKey)
                                        appliedMsg = "Applied to $n session(s) + saved as default!"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 5-Tab Axiom Category Bar: Essentials | Graphics | CPU | Automation | Controls
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(0, "Essentials", modifiedFromDefault.size.takeIf { it > 0 }),
                                Triple(1, "Graphics", null),
                                Triple(2, "CPU", null),
                                Triple(3, "Automation", null),
                                Triple(4, "Controls", null)
                            ).forEach { (idx, lbl, count) ->
                                AxiomPillChip(
                                    label = if (count != null) "$lbl · $count" else lbl,
                                    selected = activeTab == idx,
                                    onClick = { activeTab = idx }
                                )
                            }
                        }
                    }

                    // Collapsible "Changes from default" Accordion (exact Axiom craft!)
                    if (modifiedFromDefault.isNotEmpty() && activeTab <= 2) {
                        item {
                            HudCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { changesExpanded = !changesExpanded },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Changes from default", color = HudColors.HeadingInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            NexusTagBadge("${modifiedFromDefault.size}", HudColors.Cyan)
                                        }
                                        Icon(
                                            if (changesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            null,
                                            tint = HudColors.TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (changesExpanded) {
                                        HorizontalDivider(color = HudColors.BorderSubtle)
                                        modifiedFromDefault.forEach { (k, v) ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(k, color = HudColors.TextMuted, fontSize = 11.sp)
                                                Text(v, color = HudColors.HeadingInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        FishyGhostPillButton(
                                            text = "Reset all to defaults",
                                            onClick = {
                                                draftHeadless = false
                                                draftMode = SessionLightMode.DEFAULT
                                                draftRamTrim = RamTrimLevel.OFF
                                                draftFps = "30"
                                                draftCpu = CpuLimitLevel.OFF
                                                draftMute = false
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    when (activeTab) {
                        // TAB 0: ESSENTIALS (RAM Trimming, FPS Limit, Fast Flags, Headless)
                        0 -> {
                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.Memory,
                                    iconTint = HudColors.Amber,
                                    title = "RAM trimming",
                                    description = "Moves memory the game does not use out of RAM.",
                                    badge = if (draftRamTrim != RamTrimLevel.OFF) draftRamTrim.label.substringBefore(" ") else null,
                                    badgeColor = HudColors.Amber,
                                    isChanged = draftRamTrim != RamTrimLevel.OFF,
                                    onReset = { draftRamTrim = RamTrimLevel.OFF },
                                    checked = draftRamTrim != RamTrimLevel.OFF,
                                    onCheckedChange = { on ->
                                        draftRamTrim = if (on) RamTrimLevel.AGGRESSIVE else RamTrimLevel.OFF
                                    }
                                ) {
                                    if (draftRamTrim != RamTrimLevel.OFF) {
                                        NexusSegmentedControl(
                                            options = listOf("Standard", "Advanced"),
                                            selectedIndex = if (ramAdvanced) 1 else 0,
                                            onSelect = { ramAdvanced = it == 1 }
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(RamTrimLevel.BALANCED, RamTrimLevel.AGGRESSIVE, RamTrimLevel.MAXIMUM).forEach { lvl ->
                                                AxiomPillChip(
                                                    label = lvl.label,
                                                    selected = draftRamTrim == lvl,
                                                    onClick = { draftRamTrim = lvl }
                                                )
                                            }
                                        }
                                        if (ramAdvanced) {
                                            Text(
                                                "Trim fires automatically every 20s when session RAM exceeds ${draftRamTrim.thresholdMb} MB.",
                                                color = HudColors.TextSubtle,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.Speed,
                                    iconTint = HudColors.Emerald,
                                    title = "FPS limit",
                                    description = "Fewer frames need less CPU and GPU.",
                                    statusText = "Limit in use · $draftFpsInt FPS",
                                    statusColor = HudColors.Emerald,
                                    isChanged = draftFpsInt != 30,
                                    onReset = { draftFps = "30" }
                                ) {
                                    NexusUnitNumberInput(
                                        value = draftFps,
                                        unit = "FPS",
                                        onValueChange = { draftFps = it },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(8, 10, 15, 20, 30, 60).forEach { f ->
                                            AxiomPillChip(
                                                label = "$f FPS",
                                                selected = draftFpsInt == f,
                                                onClick = { draftFps = f.toString() }
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.Bolt,
                                    iconTint = HudColors.Cyan,
                                    title = "Fast flags",
                                    description = "Settings inside Roblox (ClientAppSettings.json), read when it starts.",
                                    badge = "Next start",
                                    badgeColor = HudColors.TextMuted,
                                    isChanged = draftMode != SessionLightMode.DEFAULT,
                                    onReset = { draftMode = SessionLightMode.DEFAULT }
                                ) {
                                    NexusSegmentedControl(
                                        options = SessionLightMode.entries.map { it.label },
                                        selectedIndex = SessionLightMode.entries.indexOf(draftMode).coerceAtLeast(0),
                                        onSelect = { idx ->
                                            val chosen = SessionLightMode.entries[idx]
                                            draftMode = chosen
                                            draftFps = chosen.defaultFps.toString()
                                        }
                                    )
                                }
                            }

                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.VisibilityOff,
                                    iconTint = HudColors.Amber,
                                    title = "Headless",
                                    description = "Stops drawing the 3D preview while nobody is watching. Menus and scripts keep running.",
                                    badge = "Experimental",
                                    badgeColor = HudColors.Amber,
                                    statusText = if (session.isHeadlessActive) "Active · 0% preview GPU copy" else if (draftHeadless) "Armed · activates after 20s idle" else null,
                                    statusColor = if (session.isHeadlessActive) HudColors.Emerald else HudColors.Amber,
                                    isChanged = draftHeadless,
                                    onReset = { draftHeadless = false },
                                    checked = draftHeadless,
                                    onCheckedChange = { draftHeadless = it }
                                ) {
                                    if (draftHeadless) {
                                        NexusSegmentedControl(
                                            options = listOf("Standard", "Advanced"),
                                            selectedIndex = if (headlessAdvanced) 1 else 0,
                                            onSelect = { headlessAdvanced = it == 1 }
                                        )
                                        if (headlessAdvanced) {
                                            Text(
                                                "Auto-activates 20 seconds after joining a game. Tap Full View or Wake Preview anytime to resume live picture.",
                                                color = HudColors.TextSubtle,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // TAB 1: GRAPHICS (Renderer, Resolution %, 3D FBO, Texture Quality)
                        1 -> {
                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.Layers,
                                    iconTint = HudColors.Cyan,
                                    title = "Renderer & Resolution",
                                    description = "Lowers the resolution of the whole picture to save GPU & memory.",
                                    badge = "OpenGL",
                                    badgeColor = HudColors.Emerald
                                ) {
                                    NexusSegmentedControl(
                                        options = listOf("100%", "75%", "50%", "25%"),
                                        selectedIndex = resScaleIdx,
                                        onSelect = { resScaleIdx = it }
                                    )
                                    val mult = listOf(1.0f, 0.75f, 0.5f, 0.25f)[resScaleIdx]
                                    Text(
                                        "${(session.spec.width * mult).toInt()} × ${(session.spec.height * mult).toInt()} · Applied via Display Preset",
                                        color = HudColors.TextSubtle,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.Tune,
                                    iconTint = HudColors.Amber,
                                    title = "3D resolution & low textures",
                                    description = "Draws the 3D scene with lower texture mipmaps and disables shadows/grass.",
                                    badge = "Experimental",
                                    badgeColor = HudColors.Amber,
                                    checked = fboEnabled || draftMode == SessionLightMode.ULTRALIGHT,
                                    onCheckedChange = { on ->
                                        if (on) confirmFboDialog = true else {
                                            fboEnabled = false
                                            if (draftMode == SessionLightMode.ULTRALIGHT) draftMode = SessionLightMode.LIGHT
                                        }
                                    }
                                )
                            }
                        }

                        // TAB 2: CPU (Background priority, CPU Limit, Mute Audio)
                        2 -> {
                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.Tune,
                                    iconTint = HudColors.Cyan,
                                    title = "CPU priority (renice)",
                                    description = "Gives background clones lower CPU priority so active clones stay smooth.",
                                    badge = draftCpu.label,
                                    badgeColor = HudColors.Cyan,
                                    isChanged = draftCpu != CpuLimitLevel.OFF,
                                    onReset = { draftCpu = CpuLimitLevel.OFF }
                                ) {
                                    NexusSegmentedControl(
                                        options = CpuLimitLevel.entries.map { it.label },
                                        selectedIndex = CpuLimitLevel.entries.indexOf(draftCpu).coerceAtLeast(0),
                                        onSelect = { draftCpu = CpuLimitLevel.entries[it] }
                                    )
                                }
                            }

                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.VolumeOff,
                                    iconTint = HudColors.Amber,
                                    title = "Mute session audio",
                                    description = "Silences game audio via appops to save CPU & keep multi-instance farming quiet.",
                                    isChanged = draftMute,
                                    onReset = { draftMute = false },
                                    checked = draftMute,
                                    onCheckedChange = { draftMute = it }
                                )
                            }
                        }

                        // TAB 3: AUTOMATION (Auto-Rejoin, Join Target, Safe Auto-Clicker)
                        3 -> {
                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.AutoFixHigh,
                                    iconTint = HudColors.Emerald,
                                    title = "Auto-Rejoin",
                                    description = "Automatically brings this session back when disconnected (Error 267/277/279) or stalled.",
                                    checked = recoveryConfig.masterEnabled,
                                    onCheckedChange = onToggleAutoRejoin
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        FishyPrimaryPillButton(
                                            text = "Join Target Now",
                                            onClick = onJoinTarget,
                                            modifier = Modifier.weight(1f),
                                            leadingIcon = { Icon(Icons.Default.RocketLaunch, null, tint = HudColors.OnPrimary, modifier = Modifier.size(14.dp)) }
                                        )
                                        FishyGhostPillButton(
                                            text = "Edit Target",
                                            onClick = onEditGameTarget,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            item {
                                NexusRichSettingCard(
                                    icon = Icons.Default.GpsFixed,
                                    iconTint = HudColors.Cyan,
                                    title = "Safe Auto-Clicker",
                                    description = "Taps saved screen points automatically and pauses while you touch the preview.",
                                    badge = if (session.autoClickEnabled) "${session.autoClickPoints.size} pt" else null,
                                    badgeColor = HudColors.Emerald,
                                    checked = session.autoClickEnabled,
                                    onCheckedChange = { LiveDisplayManager.toggleAutoClick(session.instanceKey) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(500L to "0.5s", 1000L to "1s", 5000L to "5s", 15000L to "15s", 60000L to "1m").forEach { (ms, lbl) ->
                                            AxiomPillChip(
                                                label = lbl,
                                                selected = session.autoClickIntervalMs == ms,
                                                onClick = { LiveDisplayManager.setAutoClickInterval(session.instanceKey, ms) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // TAB 4: CONTROLS (Live Preview + Phone Keyboard + Rotate + Back)
                        else -> {
                            item {
                                HudCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 10f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF080808))
                                                .clickable {
                                                    LiveDisplayManager.wakeFromHeadless(session.instanceKey)
                                                    onOpenFullView()
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val bmp = session.lastFrame
                                            if (session.isHeadlessActive) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("HEADLESS MODE ACTIVE", color = HudColors.Amber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    FishyGhostPillButton("Wake Live Picture", onClick = { LiveDisplayManager.wakeFromHeadless(session.instanceKey) })
                                                }
                                            } else if (bmp != null) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = session.label,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Text("Waiting for frame...", color = HudColors.TextSubtle, fontSize = 12.sp)
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            FishyGhostPillButton(
                                                text = "Keyboard",
                                                onClick = { showKeyboard = !showKeyboard },
                                                modifier = Modifier.weight(1f),
                                                leadingIcon = { Icon(Icons.Default.Keyboard, null, modifier = Modifier.size(15.dp)) }
                                            )
                                            FishyGhostPillButton(
                                                text = "Rotate",
                                                onClick = { LiveDisplayManager.toggleRotation(context, session.instanceKey) },
                                                modifier = Modifier.weight(1f),
                                                leadingIcon = { Icon(Icons.Default.ScreenRotation, null, modifier = Modifier.size(15.dp)) }
                                            )
                                            FishyGhostPillButton(
                                                text = "Back",
                                                onClick = { LiveDisplayManager.sendBack(session.instanceKey) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        if (showKeyboard) {
                                            PhoneKeyboardBar(
                                                instanceKey = session.instanceKey,
                                                onPaste = {
                                                    val clip = clipboard.getText()?.text.orEmpty()
                                                    if (clip.isNotEmpty()) LiveDisplayManager.sendText(session.instanceKey, clip)
                                                },
                                                onDismiss = { showKeyboard = false }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Bottom Unsaved-Changes Bar (exact Axiom polish!)
            NexusUnsavedChangesBar(
                changedCount = unsavedCount,
                onDiscard = {
                    draftHeadless = session.headlessEnabled
                    draftMode = session.lightMode
                    draftRamTrim = session.ramTrimLevel
                    draftFps = session.fpsLimit.toString()
                    draftCpu = session.cpuLimit
                    draftMute = session.muteAudio
                },
                onSave = {
                    if (draftMode != session.lightMode) LiveDisplayManager.setLightMode(context, session.instanceKey, draftMode)
                    if (draftFpsInt != session.fpsLimit) LiveDisplayManager.setSessionFpsLimit(context, session.instanceKey, draftFpsInt)
                    if (draftRamTrim != session.ramTrimLevel) LiveDisplayManager.setRamTrimLevel(context, session.instanceKey, draftRamTrim)
                    if (draftHeadless != session.headlessEnabled) LiveDisplayManager.setHeadlessMode(context, session.instanceKey, draftHeadless)
                    if (draftCpu != session.cpuLimit) LiveDisplayManager.setCpuLimit(context, session.instanceKey, draftCpu)
                    if (draftMute != session.muteAudio) LiveDisplayManager.setMuteAudio(context, session.instanceKey, draftMute)
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (confirmFboDialog) {
        AlertDialog(
            onDismissRequest = { confirmFboDialog = false },
            title = { Text("Turn on Ultralight 3D & Textures", fontWeight = FontWeight.Bold) },
            text = { Text("Draws the 3D scene with minimal textures and disables shadows/grass. Some games can show simpler visuals.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmFboDialog = false
                    fboEnabled = true
                    draftMode = SessionLightMode.ULTRALIGHT
                    draftFps = "10"
                }) { Text("Turn on") }
            },
            dismissButton = {
                TextButton(onClick = { confirmFboDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricCell(label: String, value: String, valueColor: Color) {
    Column {
        Text(label, color = HudColors.TextSubtle, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AxiomSettingCard(
    title: String,
    badge: String,
    badgeColor: Color,
    description: String,
    active: Boolean,
    trailing: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit)? = null
) {
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Axiom's signature thin left vertical emerald highlight bar when active
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (content != null) 116.dp else 74.dp)
                    .background(if (active) HudColors.Emerald else Color.Transparent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(title, color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                badge,
                                color = badgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (trailing != null) trailing()
                }
                Text(description, color = HudColors.TextMuted, fontSize = 11.sp, lineHeight = 15.sp)
                if (content != null) content()
            }
        }
    }
}

/**
 * Axiom `Cards` view session card (matching getaxiom.download hero dashboard):
 * 16:10 live thumbnail (or Headless canvas) + overlaid emerald Online/Headless badge +
 * session title + Mode pill + 3 color-coded RAM/FPS/CPU bars + Uptime/Restarts + Restart & Manage buttons.
 */
@Composable
fun AxiomSessionCard(
    session: LiveSessionState,
    onOpenFull: () -> Unit,
    onManage: () -> Unit,
    onRestart: () -> Unit,
    onWakeHeadless: () -> Unit
) {
    val bmp = session.lastFrame
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // 16:10 Live Preview or Headless Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF080808))
                    .clickable(onClick = onOpenFull),
                contentAlignment = Alignment.Center
            ) {
                if (session.isHeadlessActive) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "HEADLESS · SCRIPTS RUNNING",
                            color = HudColors.Amber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1C1C1C),
                            border = BorderStroke(1.dp, Color(0xFF393939)),
                            modifier = Modifier.clickable(onClick = onWakeHeadless)
                        ) {
                            Text(
                                "Wake Preview",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                } else if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = session.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Booting session...", color = HudColors.TextSubtle, fontSize = 12.sp)
                }

                // Top-left overlaid Online / Headless badge
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color(0xCC0A0A0A),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (session.isHeadlessActive) HudColors.Amber else HudColors.Emerald)
                        )
                        Text(
                            if (session.isHeadlessActive) "Headless" else session.instanceStatus.label,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Top-right Full View icon pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xCC0A0A0A),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clickable(onClick = onOpenFull)
                ) {
                    Icon(
                        Icons.Default.Fullscreen,
                        "Full View",
                        tint = Color.White,
                        modifier = Modifier.padding(5.dp).size(15.dp)
                    )
                }
            }

            // Session Title + Mode Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    session.label,
                    color = HudColors.HeadingInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = HudColors.tokens.inputBg,
                    border = BorderStroke(1.dp, HudColors.BorderSubtle)
                ) {
                    Text(
                        session.lightMode.label,
                        color = HudColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // 3 Color-Coded Axiom Metric Bars (RAM | FPS | CPU)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AxiomMiniBar(
                    label = "RAM",
                    value = if (session.memoryMb > 0) "${session.memoryMb} MB" else "—",
                    progress = (session.memoryMb / 1024f).coerceIn(0.05f, 1f),
                    color = HudColors.Amber,
                    modifier = Modifier.weight(1f)
                )
                AxiomMiniBar(
                    label = "FPS",
                    value = if (session.isHeadlessActive) "Headless" else "${session.fpsLimit}",
                    progress = if (session.isHeadlessActive) 0.08f else (session.fpsLimit / 60f).coerceIn(0.1f, 1f),
                    color = HudColors.Emerald,
                    modifier = Modifier.weight(1f)
                )
                AxiomMiniBar(
                    label = "CPU",
                    value = session.cpuLimit.label,
                    progress = when (session.cpuLimit) {
                        CpuLimitLevel.OFF -> 0.85f
                        CpuLimitLevel.LOW -> 0.50f
                        CpuLimitLevel.STRICT -> 0.22f
                    },
                    color = HudColors.Cyan,
                    modifier = Modifier.weight(1f)
                )
            }

            // Uptime & Restarts metadata line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Uptime ${SystemTelemetry.formatDuration(System.currentTimeMillis() - session.startedAtMs)}",
                    color = HudColors.TextSubtle,
                    fontSize = 11.sp
                )
                Text(
                    "Restarts ${session.restartCount}",
                    color = HudColors.TextSubtle,
                    fontSize = 11.sp
                )
            }

            // Bottom 2-Button Action Row: Restart | Manage session
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FishyGhostPillButton(
                    text = "Restart",
                    onClick = onRestart,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.Refresh, null, modifier = Modifier.size(14.dp)) }
                )
                FishyPrimaryPillButton(
                    text = "Manage session",
                    onClick = onManage,
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}

@Composable
private fun AxiomMiniBar(
    label: String,
    value: String,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = HudColors.TextSubtle, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = HudColors.HeadingInk, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(HudColors.tokens.inputBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(color)
            )
        }
    }
}

/**
 * Axiom `Compact` mobile list row (matching getaxiom.download foreground phone preview):
 * Mini thumbnail left + Name & emerald Online dot + inline RAM/FPS/Mode + Restart & Manage buttons.
 */
@Composable
fun AxiomCompactSessionRow(
    session: LiveSessionState,
    onOpenFull: () -> Unit,
    onManage: () -> Unit,
    onRestart: () -> Unit
) {
    val bmp = session.lastFrame
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onManage)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp, 42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF080808))
                    .clickable(onClick = onOpenFull),
                contentAlignment = Alignment.Center
            ) {
                if (session.isHeadlessActive) {
                    Text("HDL", color = HudColors.Amber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                } else if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = session.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("...", color = HudColors.TextSubtle, fontSize = 10.sp)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        session.label,
                        color = HudColors.HeadingInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (session.isHeadlessActive) HudColors.Amber else HudColors.Emerald)
                    )
                }
                val ramStr = if (session.memoryMb > 0) "${session.memoryMb} MB" else "—"
                val fpsStr = if (session.isHeadlessActive) "Headless" else "${session.fpsLimit} FPS"
                Text(
                    "$ramStr · $fpsStr · ${session.lightMode.label}",
                    color = HudColors.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            IconButton(onClick = onRestart, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Refresh, "Restart", tint = HudColors.TextMuted, modifier = Modifier.size(17.dp))
            }
            FishyGhostPillButton(
                text = "Manage",
                onClick = onManage
            )
        }
    }
}
