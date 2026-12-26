package io.nexusclone.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.LiveSessionState
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill

@Composable
fun SessionsScreen(
    sessions: Map<String, LiveSessionState>,
    batchStatus: String?,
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
    androidx.compose.runtime.LaunchedEffect(fullSession != null) {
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
            Text(
                "Live Sessions",
                color = HudColors.HeadingInk,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${sessions.size} active virtual display(s)",
                color = HudColors.TextMuted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))

            // Batch Actions Pill Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FishyPrimaryPillButton(
                    text = "Start All",
                    onClick = onStartAll,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                )
                FishyGhostPillButton(
                    text = "Restart",
                    onClick = onRestartRunning,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.RestartAlt, null, tint = Color(0xFF1B2A40), modifier = Modifier.size(16.dp)) }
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
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(batchStatus, color = HudColors.HeadingInk, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        FishyGhostPillButton(text = "Cancel", onClick = onCancelBatch)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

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
                            "Tap Live on any clone or press Start All to run multiple clones simultaneously with built-in Auto Clicker.",
                            color = HudColors.TextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(sessions.values.toList(), key = { it.instanceKey }) { s ->
                        HudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    s.label,
                                    color = HudColors.HeadingInk,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                HudStatusPill(
                                    text = if (s.autoClickEnabled) "AutoClick ${s.autoClickIntervalMs}ms" else s.statusText,
                                    color = if (s.autoClickEnabled) HudColors.Amber else HudColors.Emerald
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(9f / 14f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF1A1E2E))
                                        .pointerInput(s.instanceKey, s.controlModeEnabled) {
                                            detectTapGestures { offset ->
                                                if (s.controlModeEnabled && s.displayId >= 0) {
                                                    LiveDisplayManager.sendTap(
                                                        s.instanceKey,
                                                        offset.x / size.width.coerceAtLeast(1),
                                                        offset.y / size.height.coerceAtLeast(1)
                                                    )
                                                } else {
                                                    fullScreenKey = s.instanceKey
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = s.lastFrame
                                    if (bmp != null && !bmp.isRecycled) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = s.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text("Starting display...", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                    }
                                    if (s.autoClickEnabled) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val cx = s.autoClickX * size.width
                                            val cy = s.autoClickY * size.height
                                            drawCircle(Color(0xFF3BA55D), radius = 14f, center = Offset(cx, cy), style = Stroke(3f))
                                            drawCircle(Color(0x663BA55D), radius = 5f, center = Offset(cx, cy))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = { LiveDisplayManager.toggleAutoClick(s.instanceKey) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.GpsFixed,
                                            contentDescription = "Auto Clicker",
                                            tint = if (s.autoClickEnabled) HudColors.Emerald else HudColors.TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { fullScreenKey = s.instanceKey },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Fullscreen, "Full View", tint = HudColors.HeadingInk, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onRetryPreview(s.instanceKey) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, "Retry Preview", tint = HudColors.Violet, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onStopSession(s.instanceKey) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Stop, "Stop", tint = HudColors.Crimson, modifier = Modifier.size(18.dp))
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
private fun FullScreenLiveViewer(
    session: LiveSessionState,
    onClose: () -> Unit,
    onRetryPreview: () -> Unit,
    onJoinTarget: () -> Unit,
    onStop: () -> Unit
) {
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
                    .background(Color(0xFFE2E6EC))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, "Exit Full View", tint = HudColors.HeadingInk)
                    }
                    Text(session.label, color = HudColors.HeadingInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                    IconButton(onClick = { LiveDisplayManager.toggleRotation(session.instanceKey) }) {
                        Icon(Icons.Default.ScreenRotation, "Rotate", tint = HudColors.HeadingInk)
                    }
                    IconButton(onClick = { showKeyboard = !showKeyboard }) {
                        Icon(Icons.Default.Keyboard, "Keyboard", tint = if (showKeyboard) HudColors.BtnPrimaryMid else HudColors.HeadingInk)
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

        // Built-in Auto Clicker Control Panel
        if (showAutoClickerPanel && !controlsHidden) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xF0E8ECF1))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (placingTarget) "Tap anywhere on the game to place crosshair" else "Built-in Auto Clicker (${session.autoClickIntervalMs}ms)",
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
                    listOf(
                        "100ms" to 100L,
                        "500ms" to 500L,
                        "1s" to 1000L,
                        "5s" to 5000L,
                        "30s AFK" to 30_000L
                    ).forEach { (lbl, ms) ->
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
        val frameW = (liveBmp?.width ?: if (session.isLandscape) session.preset.height else session.preset.width).toFloat()
        val frameH = (liveBmp?.height ?: if (session.isLandscape) session.preset.width else session.preset.height).toFloat()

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
                            if (dx * dx + dy * dy > 324f) moved = true // > 18px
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
            val bmp = session.lastFrame
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = session.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("Live Virtual Display #${session.displayId}", color = Color(0xFF94A3B8))
            }

            // Crosshair overlay mapped to exact fitted image bounds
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

        // Built-in Virtual Keyboard bar
        if (showKeyboard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE2E6EC))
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
                    Icon(Icons.Default.Send, "Send", tint = HudColors.BtnPrimaryMid)
                }
            }
        }
    }
}
