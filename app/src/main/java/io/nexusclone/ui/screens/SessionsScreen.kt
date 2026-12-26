package io.nexusclone.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.LiveSessionState
import io.nexusclone.data.SystemTelemetrySnapshot
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.SystemTelemetry
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import java.util.Locale

@Composable
fun SessionsScreen(
    sessions: Map<String, LiveSessionState>,
    telemetry: SystemTelemetrySnapshot,
    gridColumns: Int,
    batchStatus: String?,
    onSetGridColumns: (Int) -> Unit,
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

    val fullSession = fullScreenKey?.let { sessions[it] }
    LaunchedEffect(fullSession != null) {
        onFullScreenChanged(fullSession != null)
    }
    if (fullSession != null) {
        FullScreenLiveViewer(
            session = fullSession,
            onClose = {
                fullScreenKey = null
                onFullScreenChanged(false)
            },
            onRetryPreview = { onRetryPreview(fullSession.instanceKey) },
            onJoinTarget = { onJoinTarget(fullSession.instanceKey) },
            onStop = {
                fullScreenKey = null
                onFullScreenChanged(false)
                onStopSession(fullSession.instanceKey)
            }
        )
        return
    }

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
                    Text(
                        "Live Sessions",
                        color = HudColors.HeadingInk,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${sessions.size} running · Uptime ${SystemTelemetry.formatDuration(telemetry.uptimeMs)}",
                        color = HudColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
                // Grid Column Resizer (1 / 2 / 3 / 4 columns per row)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1, 2, 3, 4).forEach { cols ->
                        FilterChip(
                            selected = gridColumns == cols,
                            onClick = { onSetGridColumns(cols) },
                            label = { Text("${cols}x", fontSize = 11.sp) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Live System Telemetry Card (CPU %, Cores, RAM GB)
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TelemetryMiniStat("CPU", "${telemetry.cpuPercent}%", "${telemetry.cpuCores} cores")
                    TelemetryMiniStat(
                        "RAM",
                        "${telemetry.ramPercent}%",
                        String.format(Locale.US, "%.1f/%.1f GB", telemetry.usedRamGb, telemetry.totalRamGb)
                    )
                    TelemetryMiniStat("Free RAM", "${telemetry.freeRamMb} MB", "${sessions.size} live")
                }
            }

            Spacer(Modifier.height(8.dp))

            // Batch Actions Pill Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FishyPrimaryPillButton(
                    text = "Start All",
                    onClick = onStartAll,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
                )
                FishyGhostPillButton(
                    text = "Restart",
                    onClick = onRestartRunning,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.RestartAlt, null, tint = HudColors.tokens.ghostText, modifier = Modifier.size(15.dp)) }
                )
                FishyGhostPillButton(
                    text = "Stop",
                    onClick = onStopAll,
                    textColor = HudColors.Crimson
                )
            }

            if (batchStatus != null) {
                Spacer(Modifier.height(8.dp))
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(batchStatus, color = HudColors.HeadingInk, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        FishyGhostPillButton(text = "Cancel", onClick = onCancelBatch)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (sessions.isEmpty()) {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No active live displays", color = HudColors.HeadingInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tap Live on any clone or press Start All to run multiple clones simultaneously.",
                            color = HudColors.TextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns.coerceIn(1, 4)),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(sessions.values.toList(), key = { it.instanceKey }) { s ->
                        val liveBmp = s.lastFrame?.takeIf { !it.isRecycled }
                        // Auto-adjust aspect ratio to match the live frame (zero black bars!)
                        val dynamicAspect = if (liveBmp != null && liveBmp.height > 0) {
                            (liveBmp.width.toFloat() / liveBmp.height.toFloat()).coerceIn(0.56f, 1.85f)
                        } else {
                            if (s.isLandscape) 16f / 9f else 9f / 16f
                        }

                        HudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(if (gridColumns >= 3) 6.dp else 10.dp)) {
                                Text(
                                    s.label,
                                    color = HudColors.HeadingInk,
                                    fontSize = if (gridColumns >= 3) 11.sp else 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                HudStatusPill(
                                    text = when {
                                        s.autoClickEnabled -> "Auto ${s.autoClickIntervalMs}ms"
                                        s.memoryMb > 0 -> "Live · ${s.memoryMb} MB"
                                        else -> "Live"
                                    },
                                    color = if (s.autoClickEnabled) HudColors.Amber else HudColors.Emerald
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(dynamicAspect)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF141824))
                                        .pointerInput(s.instanceKey) {
                                            detectTapGestures { fullScreenKey = s.instanceKey }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (liveBmp != null) {
                                        Image(
                                            bitmap = liveBmp.asImageBitmap(),
                                            contentDescription = s.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text("Starting...", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                    }
                                    if (s.autoClickEnabled) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val cx = s.autoClickX * size.width
                                            val cy = s.autoClickY * size.height
                                            drawCircle(Color(0xFF3BA55D), radius = 12f, center = Offset(cx, cy), style = Stroke(2.5f))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val iconSz = if (gridColumns >= 3) 15.dp else 18.dp
                                    val btnSz = if (gridColumns >= 3) 24.dp else 30.dp
                                    IconButton(onClick = { LiveDisplayManager.toggleAutoClick(s.instanceKey) }, modifier = Modifier.size(btnSz)) {
                                        Icon(Icons.Default.GpsFixed, "Auto Clicker", tint = if (s.autoClickEnabled) HudColors.Emerald else HudColors.TextMuted, modifier = Modifier.size(iconSz))
                                    }
                                    IconButton(onClick = { fullScreenKey = s.instanceKey }, modifier = Modifier.size(btnSz)) {
                                        Icon(Icons.Default.Fullscreen, "Full View", tint = HudColors.HeadingInk, modifier = Modifier.size(iconSz))
                                    }
                                    IconButton(onClick = { onRetryPreview(s.instanceKey) }, modifier = Modifier.size(btnSz)) {
                                        Icon(Icons.Default.Refresh, "Retry", tint = HudColors.Violet, modifier = Modifier.size(iconSz))
                                    }
                                    IconButton(onClick = { onStopSession(s.instanceKey) }, modifier = Modifier.size(btnSz)) {
                                        Icon(Icons.Default.Stop, "Stop", tint = HudColors.Crimson, modifier = Modifier.size(iconSz))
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
private fun TelemetryMiniStat(title: String, value: String, sub: String) {
    Column {
        Text(title, color = HudColors.TextSubtle, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        Text(value, color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = HudColors.TextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun FullScreenLiveViewer(
    session: LiveSessionState,
    onClose: () -> Unit,
    onRetryPreview: () -> Unit,
    onJoinTarget: () -> Unit,
    onStop: () -> Unit
) {
    val context = LocalContext.current
    var controlsHidden by remember { mutableStateOf(false) }
    var showKeyboard by remember { mutableStateOf(false) }
    var showAutoClickerPanel by remember { mutableStateOf(false) }
    var placingTarget by remember { mutableStateOf(false) }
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
                            Text("${session.memoryMb} MB", color = HudColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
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
                            "Built-in Auto Clicker",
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
                        if (placingTarget) "Tap anywhere on the game to place crosshair" else "Auto Clicker (${session.autoClickIntervalMs}ms)",
                        color = HudColors.HeadingInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FishyGhostPillButton(
                            text = if (placingTarget) "Done" else "Set Target",
                            onClick = { placingTarget = !placingTarget }
                        )
                        FishyPrimaryPillButton(
                            text = if (session.autoClickEnabled) "Stop" else "Start",
                            onClick = { LiveDisplayManager.toggleAutoClick(session.instanceKey) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("100ms" to 100L, "500ms" to 500L, "1s" to 1000L, "5s" to 5000L, "30s AFK" to 30_000L)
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
                .pointerInput(session.instanceKey, placingTarget, frameW, frameH, controlsHidden) {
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
                        if (placingTarget) {
                            LiveDisplayManager.setAutoClickTarget(session.instanceKey, nx1, ny1)
                            placingTarget = false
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

            if (session.autoClickEnabled || showAutoClickerPanel || placingTarget) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val scale = minOf(size.width / frameW, size.height / frameH)
                    val fittedW = frameW * scale
                    val fittedH = frameH * scale
                    val ox = (size.width - fittedW) / 2f
                    val oy = (size.height - fittedH) / 2f
                    val cx = ox + session.autoClickX * fittedW
                    val cy = oy + session.autoClickY * fittedH
                    val ringColor = if (session.autoClickEnabled) Color(0xFF3BA55D) else Color(0xFFC9852C)
                    drawCircle(ringColor, radius = 34f, center = Offset(cx, cy), style = Stroke(4f))
                    drawLine(ringColor, Offset(cx - 46f, cy), Offset(cx + 46f, cy), strokeWidth = 3f)
                    drawLine(ringColor, Offset(cx, cy - 46f), Offset(cx, cy + 46f), strokeWidth = 3f)
                    drawCircle(ringColor.copy(alpha = 0.35f), radius = 12f, center = Offset(cx, cy))
                }
            }
        }

        if (showKeyboard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HudColors.NavBg)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = keyboardText,
                    onValueChange = { keyboardText = it },
                    placeholder = { Text("Type text to send to game...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val clip = clipboard.getText()?.text.orEmpty()
                    if (clip.isNotEmpty()) LiveDisplayManager.sendText(session.instanceKey, clip)
                }) {
                    Icon(Icons.Default.ContentPaste, "Paste", tint = HudColors.Violet)
                }
                IconButton(onClick = {
                    if (keyboardText.isNotEmpty()) {
                        LiveDisplayManager.sendText(session.instanceKey, keyboardText)
                        LiveDisplayManager.sendEnter(session.instanceKey)
                        keyboardText = ""
                    } else {
                        LiveDisplayManager.sendEnter(session.instanceKey)
                    }
                }) {
                    Icon(Icons.Default.Send, "Send", tint = HudColors.Cyan)
                }
            }
        }
    }
}
