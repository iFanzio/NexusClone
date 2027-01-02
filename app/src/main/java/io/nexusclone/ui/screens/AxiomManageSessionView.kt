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
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import io.nexusclone.ui.theme.NexusSlidingTabs
import io.nexusclone.ui.theme.NexusToggle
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
    var activeTab by remember { mutableIntStateOf(0) } // 0=Performance, 1=Automation, 2=Controls
    var showKeyboard by remember { mutableStateOf(false) }

    FishyBackground {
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
                    FishyGhostPillButton(
                        text = "Restart",
                        onClick = onRetryPreview
                    )
                    FishyGhostPillButton(
                        text = "Stop",
                        textColor = HudColors.Crimson,
                        onClick = onStop
                    )
                }
            }
            HorizontalDivider(color = HudColors.BorderSubtle)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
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
                                    Spacer(Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        HudStatusPill(
                                            text = if (session.isHeadlessActive) "Headless" else session.instanceStatus.label,
                                            color = if (session.isHeadlessActive) HudColors.Amber else HudColors.Emerald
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
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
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
                                MetricCell("FPS CAP", if (session.isHeadlessActive) "0 (Headless)" else "${session.fpsLimit} FPS", HudColors.Emerald)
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

                // Category Tabs: Performance | Automation | Controls
                item {
                    NexusSlidingTabs(
                        tabs = listOf("Performance", "Automation", "Controls"),
                        selectedIndex = activeTab,
                        onSelect = { activeTab = it }
                    )
                }

                when (activeTab) {
                    0 -> {
                        // Headless Mode Card (with left emerald highlight bar when active)
                        item {
                            AxiomSettingCard(
                                title = "Headless",
                                badge = if (session.isHeadlessActive) "Active" else "Experimental",
                                badgeColor = if (session.isHeadlessActive) HudColors.Emerald else HudColors.Amber,
                                description = "Stops drawing the 3D preview while nobody is watching. Menus and scripts keep running with 0% preview GPU/CPU copy cost.",
                                active = session.headlessEnabled,
                                trailing = {
                                    NexusToggle(
                                        checked = session.headlessEnabled,
                                        onCheckedChange = { LiveDisplayManager.setHeadlessMode(context, session.instanceKey, it) }
                                    )
                                }
                            )
                        }

                        // Session Mode / FastFlags (Default | Light | Ultralight)
                        item {
                            AxiomSettingCard(
                                title = "Fast Flags & Mode",
                                badge = session.lightMode.label,
                                badgeColor = HudColors.Cyan,
                                description = "Writes Roblox ClientAppSettings.json FastFlags to disable shadows, post-FX, grass, and heavy textures.",
                                active = session.lightMode != SessionLightMode.DEFAULT
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SessionLightMode.entries.forEach { mode ->
                                        AxiomPillChip(
                                            label = "${mode.label} (${mode.defaultFps} FPS)",
                                            selected = session.lightMode == mode,
                                            onClick = { LiveDisplayManager.setLightMode(context, session.instanceKey, mode) }
                                        )
                                    }
                                }
                            }
                        }

                        // RAM Trimming (Off / Balanced / Aggressive / Maximum)
                        item {
                            AxiomSettingCard(
                                title = "RAM Trimming",
                                badge = session.ramTrimLevel.label,
                                badgeColor = HudColors.Amber,
                                description = "Moves unused game memory out of RAM automatically when this session exceeds the threshold.",
                                active = session.ramTrimLevel != RamTrimLevel.OFF
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RamTrimLevel.entries.forEach { lvl ->
                                        AxiomPillChip(
                                            label = lvl.label,
                                            selected = session.ramTrimLevel == lvl,
                                            onClick = { LiveDisplayManager.setRamTrimLevel(context, session.instanceKey, lvl) }
                                        )
                                    }
                                }
                            }
                        }

                        // FPS Limit
                        item {
                            AxiomSettingCard(
                                title = "FPS Limit",
                                badge = "${session.fpsLimit} FPS",
                                badgeColor = HudColors.Emerald,
                                description = "Sets the highest Roblox TaskScheduler FPS for this session. Fewer frames need less CPU and GPU.",
                                active = session.fpsLimit <= 20
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(8, 10, 15, 20, 30, 60).forEach { fps ->
                                        AxiomPillChip(
                                            label = "$fps FPS",
                                            selected = session.fpsLimit == fps,
                                            onClick = { LiveDisplayManager.setSessionFpsLimit(context, session.instanceKey, fps) }
                                        )
                                    }
                                }
                            }
                        }

                        // CPU Limit & Audio Mute
                        item {
                            AxiomSettingCard(
                                title = "CPU Priority & Audio",
                                badge = session.cpuLimit.label,
                                badgeColor = HudColors.Cyan,
                                description = "Lower process priority (renice) and mute game audio to save battery when running many clones.",
                                active = session.cpuLimit != CpuLimitLevel.OFF || session.muteAudio
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CpuLimitLevel.entries.forEach { lvl ->
                                            AxiomPillChip(
                                                label = lvl.label,
                                                selected = session.cpuLimit == lvl,
                                                onClick = { LiveDisplayManager.setCpuLimit(context, session.instanceKey, lvl) }
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Mute", color = HudColors.TextMuted, fontSize = 11.sp)
                                        NexusToggle(
                                            checked = session.muteAudio,
                                            onCheckedChange = { LiveDisplayManager.setMuteAudio(context, session.instanceKey, it) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            AxiomSettingCard(
                                title = "Auto-Rejoin",
                                badge = if (recoveryConfig.masterEnabled) "On" else "Off",
                                badgeColor = if (recoveryConfig.masterEnabled) HudColors.Emerald else HudColors.TextSubtle,
                                description = "Automatically brings this session back when disconnected (Error 267/277/279) or stalled.",
                                active = recoveryConfig.masterEnabled,
                                trailing = {
                                    NexusToggle(checked = recoveryConfig.masterEnabled, onCheckedChange = onToggleAutoRejoin)
                                }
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
                            AxiomSettingCard(
                                title = "Safe Auto-Clicker",
                                badge = if (session.autoClickEnabled) "${session.autoClickPoints.size} pt" else "Off",
                                badgeColor = if (session.autoClickEnabled) HudColors.Emerald else HudColors.TextSubtle,
                                description = "Taps saved screen points automatically and pauses while you touch the preview.",
                                active = session.autoClickEnabled,
                                trailing = {
                                    NexusToggle(
                                        checked = session.autoClickEnabled,
                                        onCheckedChange = { LiveDisplayManager.toggleAutoClick(session.instanceKey) }
                                    )
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(500L to "0.5s", 1000L to "1s", 5000L to "5s", 15000L to "15s", 60000L to "1m").forEach { (ms, lbl) ->
                                        FilterChip(
                                            selected = session.autoClickIntervalMs == ms,
                                            onClick = { LiveDisplayManager.setAutoClickInterval(session.instanceKey, ms) },
                                            colors = nexusChipColors(),
                                            label = { Text(lbl, fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }
                        }
                    }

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
