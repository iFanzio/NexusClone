package io.nexusclone.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.LiveSessionState
import io.nexusclone.display.LiveDisplayManager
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
    onRetryPreview: (String) -> Unit
) {
    var fullScreenKey by remember { mutableStateOf<String?>(null) }

    val fullSession = fullScreenKey?.let { sessions[it] }
    if (fullSession != null) {
        FullScreenLiveViewer(
            session = fullSession,
            onClose = { fullScreenKey = null },
            onRetryPreview = { onRetryPreview(fullSession.instanceKey) },
            onStop = {
                fullScreenKey = null
                onStopSession(fullSession.instanceKey)
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HudColors.BgDeep)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            "LIVE SESSIONS (${sessions.size})",
            color = HudColors.Cyan,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace
        )
        Spacer(Modifier.height(8.dp))

        // Batch Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onStartAll,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = HudColors.Emerald, contentColor = Color(0xFF04121A)),
                contentPadding = PaddingValues(vertical = 8.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("START ALL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onRestartRunning,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.RestartAlt, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("RESTART", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onStopAll,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Stop, null, tint = HudColors.Crimson, modifier = Modifier.size(16.dp))
            }
        }

        if (batchStatus != null) {
            Spacer(Modifier.height(8.dp))
            HudCard(modifier = Modifier.fillMaxWidth(), accentColor = HudColors.Cyan) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(batchStatus, color = HudColors.Cyan, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = onCancelBatch, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Text("CANCEL", fontSize = 10.sp)
                    }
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
                    Text("NO ACTIVE VIRTUAL DISPLAYS", color = HudColors.TextPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Launch any clone from Dashboard or tap START ALL to run multiple live sessions simultaneously.", color = HudColors.TextMuted, fontSize = 12.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sessions.values.toList(), key = { it.instanceKey }) { s ->
                    HudCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (s.controlModeEnabled) HudColors.Cyan else HudColors.BorderSubtle
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    s.label,
                                    color = HudColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                HudStatusPill(s.statusText.take(10), HudColors.Emerald)
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(9f / 14f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black)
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
                                    Text("Awaiting frame...", color = HudColors.TextMuted, fontSize = 11.sp)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { LiveDisplayManager.toggleControlMode(s.instanceKey) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.TouchApp,
                                        contentDescription = "Control Mode",
                                        tint = if (s.controlModeEnabled) HudColors.Cyan else HudColors.TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { fullScreenKey = s.instanceKey },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Fullscreen, contentDescription = "Full View", tint = HudColors.TextPrimary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onRetryPreview(s.instanceKey) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Retry Preview", tint = HudColors.Violet, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onStopSession(s.instanceKey) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = "Stop", tint = HudColors.Crimson, modifier = Modifier.size(18.dp))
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
    onStop: () -> Unit
) {
    var controlsHidden by remember { mutableStateOf(false) }
    var showKeyboard by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!controlsHidden) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HudColors.SurfaceCard)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Exit Full View", tint = HudColors.TextPrimary)
                    }
                    Text(session.label, color = HudColors.Cyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Row {
                    IconButton(onClick = { LiveDisplayManager.sendBack(session.instanceKey) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back in game", tint = HudColors.TextPrimary)
                    }
                    IconButton(onClick = { LiveDisplayManager.toggleRotation(session.instanceKey) }) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate", tint = HudColors.TextPrimary)
                    }
                    IconButton(onClick = { showKeyboard = !showKeyboard }) {
                        Icon(Icons.Default.Keyboard, contentDescription = "NexusClone Keyboard", tint = if (showKeyboard) HudColors.Cyan else HudColors.TextPrimary)
                    }
                    IconButton(onClick = onRetryPreview) {
                        Icon(Icons.Default.Refresh, contentDescription = "Retry Preview", tint = HudColors.Violet)
                    }
                    IconButton(onClick = { controlsHidden = true }) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = "Hide Controls", tint = HudColors.TextMuted)
                    }
                    IconButton(onClick = onStop) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop Session", tint = HudColors.Crimson)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(session.instanceKey) {
                    detectTapGestures(
                        onDoubleTap = { if (controlsHidden) controlsHidden = false },
                        onTap = { offset ->
                            LiveDisplayManager.sendTap(
                                session.instanceKey,
                                offset.x / size.width.coerceAtLeast(1),
                                offset.y / size.height.coerceAtLeast(1)
                            )
                        }
                    )
                }
                .pointerInput(session.instanceKey) {
                    var startX = 0f
                    var startY = 0f
                    var endX = 0f
                    var endY = 0f
                    detectDragGestures(
                        onDragStart = { pos ->
                            startX = pos.x; startY = pos.y; endX = pos.x; endY = pos.y
                        },
                        onDrag = { change, _ ->
                            endX = change.position.x; endY = change.position.y
                        },
                        onDragEnd = {
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val h = size.height.coerceAtLeast(1).toFloat()
                            LiveDisplayManager.sendSwipe(
                                session.instanceKey,
                                startX / w, startY / h, endX / w, endY / h
                            )
                        }
                    )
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
                Text("Live Virtual Display #${session.displayId}", color = HudColors.TextMuted)
            }
        }

        // Built-in NexusClone Virtual Keyboard bar
        if (showKeyboard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HudColors.SurfaceCard)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = keyboardText,
                    onValueChange = { keyboardText = it },
                    placeholder = { Text("Type text to send to game...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val clip = clipboard.getText()?.text.orEmpty()
                    if (clip.isNotEmpty()) {
                        LiveDisplayManager.sendText(session.instanceKey, clip)
                    }
                }) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste", tint = HudColors.Violet)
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
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = HudColors.Cyan)
                }
            }
        }
    }
}
