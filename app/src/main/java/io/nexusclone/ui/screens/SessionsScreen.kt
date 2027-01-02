package io.nexusclone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.CpuLimitLevel
import io.nexusclone.data.InstanceStatus
import io.nexusclone.data.LiveSessionState
import io.nexusclone.data.RecoveryConfig
import io.nexusclone.data.SystemTelemetrySnapshot
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.SystemTelemetry
import io.nexusclone.ui.theme.AxiomPillChip
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.ui.theme.NexusLoadingButton
import io.nexusclone.ui.theme.NexusSlidingTabs
import io.nexusclone.ui.theme.NexusToggle
import io.nexusclone.ui.theme.nexusTextFieldColors
import java.util.Locale

@Composable
fun SessionsScreen(
    clones: List<CloneInstance> = emptyList(),
    sessions: Map<String, LiveSessionState>,
    telemetry: SystemTelemetrySnapshot,
    isDetailedMode: Boolean,
    recoveryConfig: RecoveryConfig,
    batchStatus: String?,
    onSetDetailedMode: (Boolean) -> Unit,
    onToggleAutoRejoin: (Boolean) -> Unit,
    onEditGameTarget: () -> Unit,
    onStartSingleClone: (CloneInstance) -> Unit = {},
    onStartAll: () -> Unit,
    onRestartRunning: () -> Unit,
    onCancelBatch: () -> Unit,
    onStopAll: () -> Unit,
    onStopSession: (String) -> Unit,
    onRetryPreview: (String) -> Unit,
    onJoinTarget: (String) -> Unit,
    onFullScreenChanged: (Boolean) -> Unit = {}
) {
    var fullScreenKey by remember { mutableStateOf<String?>(null) }
    var manageSessionKey by remember { mutableStateOf<String?>(null) }
    var focusedKey by remember { mutableStateOf<String?>(null) }
    var confirmAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var idleScreenActive by remember { mutableStateOf(false) }

    val sessionList = remember(sessions) { sessions.values.toList() }
    val activeFocused = remember(sessionList, focusedKey) {
        sessionList.find { it.instanceKey == focusedKey } ?: sessionList.firstOrNull()
    }

    val fullSession = fullScreenKey?.let { sessions[it] }
    val manageSession = manageSessionKey?.let { sessions[it] }
    LaunchedEffect(fullSession != null || idleScreenActive || manageSession != null) {
        onFullScreenChanged(fullSession != null || idleScreenActive || manageSession != null)
    }
    if (idleScreenActive) {
        // Axiom-style pure-black OLED Idle Screen (0% GPU burn, double-tap to wake)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { idleScreenActive = false }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                Text(
                    "IDLE SCREEN",
                    color = Color(0xFF555555),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
                Text(
                    "${sessions.size} online",
                    color = Color(0xFF58D7A1),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "CPU ${telemetry.cpuPercent}%  ·  RAM ${telemetry.ramPercent}%  ·  Up ${SystemTelemetry.formatDuration(telemetry.uptimeMs)}",
                    color = Color(0xFF7A7A7A),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "Double-tap anywhere to wake",
                    color = Color(0xFF444444),
                    fontSize = 11.sp
                )
            }
        }
        return
    }
    if (fullSession != null) {
        FullScreenLiveViewer(
            session = fullSession,
            allSessions = sessionList,
            onSwitchSession = { newKey ->
                LiveDisplayManager.wakeFromHeadless(newKey)
                fullScreenKey = newKey
            },
            onClose = {
                fullScreenKey = null
                onFullScreenChanged(manageSession != null)
            },
            onRetryPreview = { onRetryPreview(fullSession.instanceKey) },
            onJoinTarget = { onJoinTarget(fullSession.instanceKey) },
            onStop = {
                fullScreenKey = null
                manageSessionKey = null
                onFullScreenChanged(false)
                onStopSession(fullSession.instanceKey)
            }
        )
        return
    }
    if (manageSession != null) {
        AxiomManageSessionView(
            session = manageSession,
            recoveryConfig = recoveryConfig,
            onBack = { manageSessionKey = null },
            onOpenFullView = { fullScreenKey = manageSession.instanceKey },
            onRetryPreview = { onRetryPreview(manageSession.instanceKey) },
            onJoinTarget = { onJoinTarget(manageSession.instanceKey) },
            onToggleAutoRejoin = onToggleAutoRejoin,
            onEditGameTarget = {
                manageSessionKey = null
                onEditGameTarget()
            },
            onStop = {
                manageSessionKey = null
                onStopSession(manageSession.instanceKey)
            }
        )
        return
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isWideScreen = screenWidthDp >= 600

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Axiom Unified Action Toolbar (no redundant big title — Topbar has it!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudStatusPill(
                        text = "${sessions.size} Online",
                        color = if (sessions.isNotEmpty()) HudColors.Emerald else HudColors.TextSubtle
                    )
                    Text(
                        "CPU ${telemetry.cpuPercent}% · RAM ${telemetry.ramPercent}%",
                        color = HudColors.TextMuted,
                        fontSize = 11.sp
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HudColors.tokens.ghostBg,
                        border = BorderStroke(1.dp, HudColors.tokens.ghostBorder),
                        modifier = Modifier.size(34.dp)
                    ) {
                        IconButton(onClick = { idleScreenActive = true }) {
                            Icon(Icons.Default.VisibilityOff, "Idle Screen", tint = HudColors.tokens.ghostText, modifier = Modifier.size(16.dp))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HudColors.tokens.ghostBg,
                        border = BorderStroke(1.dp, HudColors.tokens.ghostBorder),
                        modifier = Modifier.size(34.dp)
                    ) {
                        IconButton(onClick = onRestartRunning) {
                            Icon(Icons.Default.RestartAlt, "Restart All", tint = HudColors.tokens.ghostText, modifier = Modifier.size(17.dp))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HudColors.tokens.ghostBg,
                        border = BorderStroke(1.dp, HudColors.tokens.ghostBorder),
                        modifier = Modifier.size(34.dp)
                    ) {
                        IconButton(onClick = onStopAll) {
                            Icon(Icons.Default.Stop, "Stop All", tint = HudColors.Crimson, modifier = Modifier.size(17.dp))
                        }
                    }
                    NexusLoadingButton(
                        text = "Start All",
                        loadingText = "Queue...",
                        isLoading = batchStatus != null,
                        onClick = onStartAll,
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = HudColors.OnPrimary, modifier = Modifier.size(14.dp)) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Axiom Filter Strip: All | Online | Offline + Cards | Compact
            var sessionFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Online, 2=Offline
            val offlineClones = remember(clones, sessions) { clones.filter { !sessions.containsKey(it.instanceKey) } }
            val totalCount = maxOf(clones.size, sessionList.size)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AxiomPillChip("All $totalCount", sessionFilter == 0, onClick = { sessionFilter = 0 })
                AxiomPillChip("Online ${sessionList.size}", sessionFilter == 1, onClick = { sessionFilter = 1 }, dotColor = HudColors.Emerald)
                AxiomPillChip("Offline ${offlineClones.size}", sessionFilter == 2, onClick = { sessionFilter = 2 }, dotColor = HudColors.TextSubtle)
            }

            Spacer(Modifier.height(8.dp))

            // Axiom View Switcher: Cards | Compact
            NexusSlidingTabs(
                tabs = listOf("Cards", "Compact"),
                selectedIndex = if (isDetailedMode) 0 else 1,
                onSelect = { onSetDetailedMode(it == 0) }
            )

            if (batchStatus != null) {
                Spacer(Modifier.height(8.dp))
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(batchStatus, color = HudColors.HeadingInk, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        FishyGhostPillButton(text = "Cancel", onClick = onCancelBatch)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val visibleOnline = if (sessionFilter == 2) emptyList() else sessionList
            val visibleOffline = if (sessionFilter == 1) emptyList() else offlineClones

            if (visibleOnline.isEmpty() && visibleOffline.isEmpty()) {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No sessions here", color = HudColors.HeadingInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap Start All above to boot clones sequentially with Headless & FastFlags, or create sessions in Library.",
                            color = HudColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            } else if (isDetailedMode) {
                // AXIOM CARDS GRID (Online + Offline sessions unified!)
                val cols = if (isWideScreen) 2 else 1
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    items(visibleOnline, key = { it.instanceKey }) { s ->
                        AxiomSessionCard(
                            session = s,
                            onOpenFull = {
                                LiveDisplayManager.wakeFromHeadless(s.instanceKey)
                                fullScreenKey = s.instanceKey
                            },
                            onManage = { manageSessionKey = s.instanceKey },
                            onRestart = { onRetryPreview(s.instanceKey) },
                            onWakeHeadless = { LiveDisplayManager.wakeFromHeadless(s.instanceKey) }
                        )
                    }
                    items(visibleOffline, key = { "off_${it.instanceKey}" }) { inst ->
                        HudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(inst.displayLabel, color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    HudStatusPill("Offline", HudColors.TextSubtle)
                                }
                                Text("Slot #${inst.userId + 1} · Ready to boot with FastFlags & Headless", color = HudColors.TextMuted, fontSize = 11.sp)
                                FishyPrimaryPillButton(
                                    text = "Start session",
                                    onClick = { onStartSingleClone(inst) },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = HudColors.OnPrimary, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            } else {
                // AXIOM COMPACT MOBILE LIST (Online + Offline unified!)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    items(visibleOnline, key = { it.instanceKey }) { s ->
                        AxiomCompactSessionRow(
                            session = s,
                            onOpenFull = {
                                LiveDisplayManager.wakeFromHeadless(s.instanceKey)
                                fullScreenKey = s.instanceKey
                            },
                            onManage = { manageSessionKey = s.instanceKey },
                            onRestart = { onRetryPreview(s.instanceKey) }
                        )
                    }
                    items(visibleOffline, key = { "off_row_${it.instanceKey}" }) { inst ->
                        HudCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inst.displayLabel, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    HudStatusPill("Offline · Slot #${inst.userId + 1}", HudColors.TextSubtle)
                                }
                                FishyPrimaryPillButton(
                                    text = "Start",
                                    onClick = { onStartSingleClone(inst) },
                                    leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = HudColors.OnPrimary, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    confirmAction?.let { (title, action) ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = { Text("Confirm this action so a stray tap won't interrupt an active game.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmAction = null
                    action()
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text("Cancel") }
            }
        )
    }
}

private fun statusPillColor(status: InstanceStatus): Color = when (status) {
    InstanceStatus.IN_GAME -> HudColors.Emerald
    InstanceStatus.TELEPORTING, InstanceStatus.STARTING, InstanceStatus.JOINING -> HudColors.Amber
    InstanceStatus.LOCKED, InstanceStatus.BANNED, InstanceStatus.DISCONNECTED, InstanceStatus.SIGNED_OUT -> HudColors.Crimson
    else -> HudColors.Violet
}

@Composable
private fun ModePill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) HudColors.tokens.btnMid else Color.Transparent,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else HudColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CompactSessionCard(
    session: LiveSessionState,
    onOpenFull: () -> Unit,
    onFocusDetailed: () -> Unit,
    onRetry: () -> Unit,
    onStop: () -> Unit
) {
    val liveBmp = session.lastFrame?.takeIf { !it.isRecycled }
    val dynamicAspect = if (liveBmp != null && liveBmp.height > 0) {
        (liveBmp.width.toFloat() / liveBmp.height.toFloat()).coerceIn(0.62f, 1.85f)
    } else {
        if (session.isLandscape) 16f / 9f else 9f / 16f
    }

    HudCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    session.label,
                    color = HudColors.HeadingInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                HudStatusPill(
                    text = when {
                        session.instanceStatus != InstanceStatus.IN_GAME -> session.instanceStatus.label
                        session.autoClickEnabled -> "Auto"
                        session.memoryMb > 0 -> "${session.memoryMb} MB"
                        else -> "Live"
                    },
                    color = if (session.autoClickEnabled) HudColors.Amber else statusPillColor(session.instanceStatus)
                )
            }

            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(dynamicAspect)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF141824))
                    .pointerInput(session.instanceKey) {
                        detectTapGestures(
                            onTap = { onFocusDetailed() },
                            onDoubleTap = { onOpenFull() }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (liveBmp != null) {
                    Image(
                        bitmap = liveBmp.asImageBitmap(),
                        contentDescription = session.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Starting...", color = Color(0xFF94A3B8), fontSize = 10.sp)
                }
                if (session.autoClickEnabled) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        session.autoClickPoints.forEach { pt ->
                            drawCircle(
                                Color(0xFF3BA55D),
                                radius = 9f,
                                center = Offset(pt.x * size.width, pt.y * size.height),
                                style = Stroke(2.2f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { LiveDisplayManager.toggleAutoClick(session.instanceKey) }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Default.GpsFixed,
                        "Auto Clicker",
                        tint = if (session.autoClickEnabled) HudColors.Emerald else HudColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onOpenFull, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Fullscreen, "Full View", tint = HudColors.HeadingInk, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onRetry, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Refresh, "Refresh", tint = HudColors.Violet, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onStop, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Stop, "Stop", tint = HudColors.Crimson, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DetailedSessionView(
    focused: LiveSessionState,
    otherSessions: List<LiveSessionState>,
    isWideScreen: Boolean,
    recoveryConfig: RecoveryConfig,
    onSelectInstance: (String) -> Unit,
    onOpenFull: () -> Unit,
    onRejoin: () -> Unit,
    onRetryPreview: () -> Unit,
    onStop: () -> Unit,
    onToggleAutoRejoin: (Boolean) -> Unit,
    onEditGameTarget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var hideDetails by remember { mutableStateOf(false) }
    var showInlineKeyboard by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()
    val liveBmp = focused.lastFrame?.takeIf { !it.isRecycled }
    val dynamicAspect = if (liveBmp != null && liveBmp.height > 0) {
        (liveBmp.width.toFloat() / liveBmp.height.toFloat()).coerceIn(0.65f, 1.85f)
    } else {
        if (focused.isLandscape) 16f / 9f else 9f / 16f
    }

    val gameTargetText = remember(recoveryConfig, focused.instanceKey) {
        val perInstance = recoveryConfig.targets[focused.instanceKey]
        val raw = perInstance?.targetUrlOrPlaceId?.takeIf { it.isNotBlank() }
            ?: recoveryConfig.sharedFallbackTarget.takeIf { it.isNotBlank() }
        when {
            raw == null -> "Not set"
            raw.length > 22 -> raw.take(20) + "…"
            else -> raw
        }
    }

    val autoClickSummary = remember(focused.autoClickEnabled, focused.autoClickIntervalMs, focused.autoClickPoints.size) {
        if (!focused.autoClickEnabled) {
            "Off (${focused.autoClickPoints.size} pt)"
        } else {
            val sec = if (focused.autoClickIntervalMs >= 1000L) {
                "${focused.autoClickIntervalMs / 1000L}s"
            } else {
                "${focused.autoClickIntervalMs}ms"
            }
            "Every $sec · ${focused.autoClickPoints.size} pt"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HudCard(modifier = Modifier.fillMaxWidth()) {
            val previewSection: @Composable (Modifier) -> Unit = { paneMod ->
                Column(modifier = paneMod, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(dynamicAspect)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF141824))
                            .pointerInput(focused.instanceKey) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        LiveDisplayManager.sendTap(focused.instanceKey, nx, ny)
                                    },
                                    onDoubleTap = { onOpenFull() }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (liveBmp != null) {
                            Image(
                                bitmap = liveBmp.asImageBitmap(),
                                contentDescription = focused.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text("Starting virtual display...", color = Color(0xFF94A3B8), fontSize = 12.sp)
                        }

                        if (focused.autoClickEnabled) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xCC111827),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(HudColors.Emerald)
                                    )
                                    Text(
                                        if (focused.safeAutoTap) "Safe auto-tap (${focused.autoClickPoints.size})" else "Auto-tap (${focused.autoClickPoints.size})",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                focused.autoClickPoints.forEach { pt ->
                                    drawCircle(
                                        Color(0xFF3BA55D),
                                        radius = 13f,
                                        center = Offset(pt.x * size.width, pt.y * size.height),
                                        style = Stroke(2.5f)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            FishyGhostPillButton(
                                text = "Keyboard",
                                onClick = { showInlineKeyboard = !showInlineKeyboard },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Keyboard,
                                        null,
                                        tint = if (showInlineKeyboard) HudColors.Cyan else HudColors.tokens.ghostText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                            IconButton(
                                onClick = { LiveDisplayManager.toggleRotation(context, focused.instanceKey) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ScreenRotation, "Rotate", tint = HudColors.TextMuted, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = onOpenFull, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Fullscreen, "Full View", tint = HudColors.HeadingInk, modifier = Modifier.size(18.dp))
                            }
                        }

                        FishyGhostPillButton(
                            text = if (hideDetails) "Show details" else "Hide details",
                            onClick = { hideDetails = !hideDetails },
                            leadingIcon = {
                                Icon(
                                    if (hideDetails) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    null,
                                    tint = HudColors.tokens.ghostText,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }

                    if (showInlineKeyboard) {
                        PhoneKeyboardBar(
                            instanceKey = focused.instanceKey,
                            onPaste = {
                                val clip = clipboard.getText()?.text.orEmpty()
                                if (clip.isNotEmpty()) LiveDisplayManager.sendText(focused.instanceKey, clip)
                            },
                            onDismiss = { showInlineKeyboard = false }
                        )
                    }
                }
            }

            val detailsSection: @Composable (Modifier) -> Unit = { paneMod ->
                Column(modifier = paneMod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                focused.label,
                                color = HudColors.HeadingInk,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val runDur = SystemTelemetry.formatDuration(System.currentTimeMillis() - focused.startedAtMs)
                            val ramLabel = if (focused.memoryMb > 0) "${focused.memoryMb} MB" else "—"
                            Text(
                                "RAM $ramLabel · ${focused.spec.fps} FPS · Up $runDur",
                                color = HudColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        HudStatusPill(
                            text = focused.instanceStatus.label,
                            color = statusPillColor(focused.instanceStatus)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FishyPrimaryPillButton(
                            text = "Rejoin",
                            onClick = onRejoin,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.Default.RocketLaunch, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                        )
                        FishyGhostPillButton(
                            text = "Stop",
                            onClick = onStop,
                            modifier = Modifier.weight(1f),
                            textColor = HudColors.Crimson,
                            leadingIcon = { Icon(Icons.Default.Stop, null, tint = HudColors.Crimson, modifier = Modifier.size(14.dp)) }
                        )
                        IconButton(onClick = onRetryPreview, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Refresh, "Refresh preview", tint = HudColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }

                    HorizontalDivider(color = HudColors.tokens.cardBorder)

                    // Row 1: Auto-rejoin
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-rejoin", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Log + OCR watchdog & timed refresh", color = HudColors.TextMuted, fontSize = 11.sp)
                        }
                        NexusToggle(
                            checked = recoveryConfig.masterEnabled,
                            onCheckedChange = onToggleAutoRejoin
                        )
                    }

                    HorizontalDivider(color = HudColors.tokens.cardBorder)

                    // Row 2: Game target
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onEditGameTarget)
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Game", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Where it joins on start & rejoin", color = HudColors.TextMuted, fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                gameTargetText,
                                color = if (gameTargetText == "Not set") HudColors.TextSubtle else HudColors.HeadingInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            Icon(Icons.Default.ChevronRight, null, tint = HudColors.TextSubtle, modifier = Modifier.size(16.dp))
                        }
                    }

                    HorizontalDivider(color = HudColors.tokens.cardBorder)

                    // Row 3: Multi-Point Auto-Clicker
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { LiveDisplayManager.toggleAutoClick(focused.instanceKey) }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-clicker", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (focused.shareAutoClickAll) "Shared across all clones · Safe tap" else "Tap to toggle · Full View to add points",
                                color = HudColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            autoClickSummary,
                            color = if (focused.autoClickEnabled) HudColors.Emerald else HudColors.TextSubtle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    HorizontalDivider(color = HudColors.tokens.cardBorder)

                    // Row 4: Per-Instance CPU Limit
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = when (focused.cpuLimit) {
                                    CpuLimitLevel.OFF -> CpuLimitLevel.LOW
                                    CpuLimitLevel.LOW -> CpuLimitLevel.STRICT
                                    CpuLimitLevel.STRICT -> CpuLimitLevel.OFF
                                }
                                LiveDisplayManager.setCpuLimit(context, focused.instanceKey, next)
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CPU limit", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Lowers background priority via renice", color = HudColors.TextMuted, fontSize = 11.sp)
                        }
                        HudStatusPill(
                            text = focused.cpuLimit.label,
                            color = if (focused.cpuLimit == CpuLimitLevel.OFF) HudColors.TextSubtle else HudColors.Amber
                        )
                    }

                    HorizontalDivider(color = HudColors.tokens.cardBorder)

                    // Row 5: Per-Instance Mute Audio
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mute audio", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Silence game audio for this instance", color = HudColors.TextMuted, fontSize = 11.sp)
                        }
                        NexusToggle(
                            checked = focused.muteAudio,
                            onCheckedChange = { LiveDisplayManager.setMuteAudio(context, focused.instanceKey, it) }
                        )
                    }
                }
            }

            if (isWideScreen && !hideDetails) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    previewSection(Modifier.weight(1.25f))
                    detailsSection(Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    previewSection(Modifier.fillMaxWidth())
                    if (!hideDetails) {
                        HorizontalDivider(color = HudColors.tokens.cardBorder)
                        detailsSection(Modifier.fillMaxWidth())
                    }
                }
            }
        }

        if (otherSessions.isNotEmpty()) {
            Text(
                "OTHER INSTANCES",
                color = HudColors.TextSubtle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(otherSessions, key = { it.instanceKey }) { other ->
                    val otherBmp = other.lastFrame?.takeIf { !it.isRecycled }
                    HudCard(
                        modifier = Modifier
                            .width(142.dp)
                            .clickable { onSelectInstance(other.instanceKey) }
                    ) {
                        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF141824)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (otherBmp != null) {
                                    Image(
                                        bitmap = otherBmp.asImageBitmap(),
                                        contentDescription = other.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text("Starting...", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    other.label,
                                    color = HudColors.HeadingInk,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (other.memoryMb > 0) {
                                    Text("${other.memoryMb}M", color = HudColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.Medium)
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
private fun FullScreenLiveViewer(
    session: LiveSessionState,
    allSessions: List<LiveSessionState> = emptyList(),
    onSwitchSession: (String) -> Unit = {},
    onClose: () -> Unit,
    onRetryPreview: () -> Unit,
    onJoinTarget: () -> Unit,
    onStop: () -> Unit
) {
    val context = LocalContext.current
    var controlsHidden by remember { mutableStateOf(false) }
    var showKeyboard by remember { mutableStateOf(false) }
    var showAutoClickerPanel by remember { mutableStateOf(false) }
    var addingPoints by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1320))
    ) {
        if (!controlsHidden) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HudColors.NavBg)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, "Exit Full View", tint = HudColors.HeadingInk)
                    }
                    Column {
                        Text(session.label, color = HudColors.HeadingInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (session.memoryMb > 0) {
                            Text("${session.memoryMb} MB · ${session.instanceStatus.label}", color = HudColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Row {
                    IconButton(onClick = { LiveDisplayManager.sendBack(session.instanceKey) }) {
                        Icon(Icons.Default.ArrowBack, "Back in game", tint = HudColors.HeadingInk)
                    }
                    IconButton(onClick = onJoinTarget) {
                        Icon(Icons.Default.RocketLaunch, "Join saved game", tint = HudColors.Emerald)
                    }
                    IconButton(onClick = { showAutoClickerPanel = !showAutoClickerPanel }) {
                        Icon(
                            Icons.Default.GpsFixed,
                            "Multi-Point Auto Clicker",
                            tint = if (session.autoClickEnabled || showAutoClickerPanel) HudColors.Emerald else HudColors.HeadingInk
                        )
                    }
                    IconButton(onClick = { LiveDisplayManager.toggleRotation(context, session.instanceKey) }) {
                        Icon(Icons.Default.ScreenRotation, "Rotate", tint = HudColors.HeadingInk)
                    }
                    IconButton(onClick = { showKeyboard = !showKeyboard }) {
                        Icon(Icons.Default.Keyboard, "Keyboard", tint = if (showKeyboard) HudColors.Cyan else HudColors.HeadingInk)
                    }
                    IconButton(onClick = onRetryPreview) {
                        Icon(Icons.Default.Refresh, "Retry Preview", tint = HudColors.Violet)
                    }
                    IconButton(onClick = { controlsHidden = true }) {
                        Icon(Icons.Default.VisibilityOff, "Hide Controls", tint = HudColors.TextMuted)
                    }
                    IconButton(onClick = onStop) {
                        Icon(Icons.Default.Stop, "Stop", tint = HudColors.Crimson)
                    }
                }
            }
            if (allSessions.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HudColors.NavBg)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allSessions.forEach { s ->
                        AxiomPillChip(
                            label = s.label,
                            selected = s.instanceKey == session.instanceKey,
                            onClick = { onSwitchSession(s.instanceKey) },
                            dotColor = if (s.isHeadlessActive) HudColors.Amber else HudColors.Emerald
                        )
                    }
                }
            }
        }

        if (showAutoClickerPanel && !controlsHidden) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HudColors.NavBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (addingPoints) "Tap game to add point #${session.autoClickPoints.size + 1}"
                        else "Auto Clicker · ${session.autoClickPoints.size} pt (${session.autoClickIntervalMs}ms)",
                        color = HudColors.HeadingInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FishyGhostPillButton(
                            text = if (addingPoints) "Done" else "+ Point",
                            onClick = { addingPoints = !addingPoints }
                        )
                        FishyGhostPillButton(
                            text = "Reset",
                            onClick = { LiveDisplayManager.clearAutoClickPoints(context, session.instanceKey) }
                        )
                        FishyPrimaryPillButton(
                            text = if (session.autoClickEnabled) "Stop" else "Start",
                            onClick = { LiveDisplayManager.toggleAutoClick(session.instanceKey) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = session.shareAutoClickAll,
                        onClick = { LiveDisplayManager.setShareAutoClickAll(context, session.instanceKey, !session.shareAutoClickAll) },
                        label = { Text("Share All", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = session.safeAutoTap,
                        onClick = { LiveDisplayManager.setSafeAutoTap(context, session.instanceKey, !session.safeAutoTap) },
                        label = { Text("Safe Tap", fontSize = 11.sp) }
                    )
                    listOf("100ms" to 100L, "500ms" to 500L, "1s" to 1000L, "5s" to 5000L, "20s" to 20_000L)
                        .forEach { (lbl, ms) ->
                            FilterChip(
                                selected = session.autoClickIntervalMs == ms,
                                onClick = { LiveDisplayManager.setAutoClickInterval(session.instanceKey, ms) },
                                label = { Text(lbl, fontSize = 11.sp) }
                            )
                        }
                }
            }
        }

        val liveBmp = session.lastFrame?.takeIf { !it.isRecycled }
        val frameW = (liveBmp?.width ?: if (session.isLandscape) session.spec.height else session.spec.width).toFloat()
        val frameH = (liveBmp?.height ?: if (session.isLandscape) session.spec.width else session.spec.height).toFloat()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(session.instanceKey, addingPoints, frameW, frameH, controlsHidden) {
                    fun mapToNormalized(pos: Offset): Pair<Float, Float> {
                        val boxW = size.width.coerceAtLeast(1).toFloat()
                        val boxH = size.height.coerceAtLeast(1).toFloat()
                        val scale = minOf(boxW / frameW, boxH / frameH)
                        val fittedW = frameW * scale
                        val fittedH = frameH * scale
                        val offsetX = (boxW - fittedW) / 2f
                        val offsetY = (boxH - fittedH) / 2f
                        val nx = ((pos.x - offsetX) / fittedW).coerceIn(0f, 1f)
                        val ny = ((pos.y - offsetY) / fittedH).coerceIn(0f, 1f)
                        return nx to ny
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startPos = down.position
                        var lastPos = startPos
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            lastPos = change.position
                            val dx = lastPos.x - startPos.x
                            val dy = lastPos.y - startPos.y
                            if (dx * dx + dy * dy > 324f) moved = true
                            if (!change.pressed) break
                        }
                        if (controlsHidden && !moved && startPos.y < 120f) {
                            controlsHidden = false
                            return@awaitEachGesture
                        }
                        val (nx1, ny1) = mapToNormalized(startPos)
                        if (addingPoints) {
                            LiveDisplayManager.addAutoClickPoint(context, session.instanceKey, nx1, ny1)
                        } else if (moved) {
                            val (nx2, ny2) = mapToNormalized(lastPos)
                            LiveDisplayManager.sendSwipe(session.instanceKey, nx1, ny1, nx2, ny2)
                        } else {
                            LiveDisplayManager.sendTap(session.instanceKey, nx1, ny1)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (liveBmp != null) {
                Image(
                    bitmap = liveBmp.asImageBitmap(),
                    contentDescription = session.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("Live Virtual Display", color = Color(0xFF94A3B8))
            }

            if (session.autoClickEnabled || showAutoClickerPanel || addingPoints) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val scale = minOf(size.width / frameW, size.height / frameH)
                    val fittedW = frameW * scale
                    val fittedH = frameH * scale
                    val ox = (size.width - fittedW) / 2f
                    val oy = (size.height - fittedH) / 2f
                    val ringColor = if (session.autoClickEnabled) Color(0xFF3BA55D) else Color(0xFFC9852C)
                    session.autoClickPoints.forEach { pt ->
                        val cx = ox + pt.x * fittedW
                        val cy = oy + pt.y * fittedH
                        drawCircle(ringColor, radius = 30f, center = Offset(cx, cy), style = Stroke(3.5f))
                        drawLine(ringColor, Offset(cx - 40f, cy), Offset(cx + 40f, cy), strokeWidth = 2.5f)
                        drawLine(ringColor, Offset(cx, cy - 40f), Offset(cx, cy + 40f), strokeWidth = 2.5f)
                        drawCircle(ringColor.copy(alpha = 0.35f), radius = 10f, center = Offset(cx, cy))
                    }
                }
            }
        }

        if (showKeyboard) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HudColors.NavBg)
                    .padding(8.dp)
            ) {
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

/**
 * Real Phone Keyboard IME bridge:
 * Automatically focuses and pops up the user's native Android keyboard (Gboard/SwiftKey/etc.).
 * Every character typed, swipe-typed word, Backspace press, and Enter/Send key streams directly
 * into the active VirtualDisplay in real time.
 */
@Composable
internal fun PhoneKeyboardBar(
    instanceKey: String,
    onPaste: () -> Unit,
    onDismiss: () -> Unit
) {
    val sentinel = "\u200B"
    var imeBuffer by remember(instanceKey) { mutableStateOf(sentinel) }
    var lastTypedPreview by remember(instanceKey) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(instanceKey) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = imeBuffer,
            onValueChange = { incoming ->
                when {
                    incoming.isEmpty() -> {
                        // User pressed Backspace on phone keyboard
                        LiveDisplayManager.sendBackspace(instanceKey)
                        lastTypedPreview = lastTypedPreview.dropLast(1)
                        imeBuffer = sentinel
                    }
                    incoming.length > sentinel.length -> {
                        val added = incoming.removePrefix(sentinel)
                        if (added.isNotEmpty()) {
                            LiveDisplayManager.sendText(instanceKey, added)
                            lastTypedPreview = (lastTypedPreview + added).takeLast(32)
                        }
                        imeBuffer = sentinel
                    }
                    else -> {
                        imeBuffer = sentinel
                    }
                }
            },
            placeholder = {
                Text(
                    if (lastTypedPreview.isBlank()) "Phone keyboard active — type directly..."
                    else lastTypedPreview,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = nexusTextFieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(
                onSend = {
                    LiveDisplayManager.sendEnter(instanceKey)
                    lastTypedPreview = ""
                },
                onDone = {
                    LiveDisplayManager.sendEnter(instanceKey)
                    lastTypedPreview = ""
                }
            ),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
        )
        IconButton(onClick = onPaste) {
            Icon(Icons.Default.ContentPaste, "Paste", tint = HudColors.Violet)
        }
        IconButton(onClick = {
            LiveDisplayManager.sendEnter(instanceKey)
            lastTypedPreview = ""
        }) {
            Icon(Icons.Default.Send, "Enter", tint = HudColors.Cyan)
        }
        IconButton(onClick = {
            keyboardController?.hide()
            onDismiss()
        }) {
            Icon(Icons.Default.Close, "Close keyboard", tint = HudColors.TextMuted)
        }
    }
}
