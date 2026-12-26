package io.nexusclone.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.HostAppItem
import io.nexusclone.data.LiveSessionState
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    clones: List<CloneInstance>,
    hostApps: List<HostAppItem>,
    liveSessions: Map<String, LiveSessionState>,
    controlsMode: ControlsMode,
    controlsDetail: String,
    freeRamMb: Long,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onCloneApp: (HostAppItem, Boolean) -> Unit,
    onPickApkFile: () -> Unit,
    onLaunchLive: (CloneInstance) -> Unit,
    onLaunchForeground: (CloneInstance) -> Unit,
    onStopInstance: (CloneInstance) -> Unit,
    onClearData: (CloneInstance) -> Unit,
    onDeleteInstance: (CloneInstance) -> Unit,
    onOpenControls: () -> Unit,
    onOpenLogs: () -> Unit,
    onCopyDiagnostics: () -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingCoverApp by remember { mutableStateOf<HostAppItem?>(null) }
    var pendingDelete by remember { mutableStateOf<CloneInstance?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HudColors.BgDeep)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // HUD Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "NEXUSCLONE",
                    color = HudColors.Cyan,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                Text(
                    "KEYLESS VIRTUAL CONTAINER HUD",
                    color = HudColors.TextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Row {
                IconButton(onClick = onOpenLogs) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = "Logs & Discord", tint = HudColors.Cyan)
                }
                IconButton(onClick = onCopyDiagnostics) {
                    Icon(Icons.Default.BugReport, contentDescription = "Diagnostics", tint = HudColors.Violet)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = HudColors.TextPrimary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Telemetry Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryTile("CLONES", "${clones.size}", HudColors.Cyan, Modifier.weight(1f))
            TelemetryTile("LIVE", "${liveSessions.size}", HudColors.Emerald, Modifier.weight(1f))
            TelemetryTile("FREE RAM", "${freeRamMb}M", HudColors.Violet, Modifier.weight(1f))
        }

        Spacer(Modifier.height(10.dp))

        // Controls Bridge Banner
        HudCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenControls() },
            accentColor = if (controlsMode == ControlsMode.NONE) HudColors.Amber else HudColors.Emerald
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Default.Link,
                        contentDescription = null,
                        tint = if (controlsMode == ControlsMode.NONE) HudColors.Amber else HudColors.Emerald
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "CONTROLS BRIDGE: ${controlsMode.label.uppercase()}",
                            color = HudColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            controlsDetail,
                            color = HudColors.TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    "SETUP",
                    color = HudColors.Cyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showAddSheet = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = HudColors.Cyan, contentColor = Color(0xFF04121A)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("CLONE APP", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            OutlinedButton(
                onClick = onPickApkFile,
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("APK", fontFamily = FontFamily.Monospace)
            }
        }

        if (isBusy) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = HudColors.Cyan)
                Spacer(Modifier.width(8.dp))
                Text("Working on virtual container...", color = HudColors.Cyan, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (clones.isEmpty()) {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "NO CLONED INSTANCES",
                        color = HudColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tap CLONE APP to add Roblox or any installed Android app into an isolated instance.",
                        color = HudColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(clones, key = { it.instanceKey }) { inst ->
                    val isLive = liveSessions.containsKey(inst.instanceKey)
                    HudCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (isLive) HudColors.Emerald else HudColors.BorderSubtle
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            inst.displayLabel,
                                            color = HudColors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (inst.isRobloxVariant) {
                                            Spacer(Modifier.width(8.dp))
                                            HudStatusPill("ROBLOX", HudColors.Violet)
                                        }
                                    }
                                    Text(
                                        "${inst.packageName} · Slot #${inst.userId + 1} · v${inst.versionName}",
                                        color = HudColors.TextMuted,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                HudStatusPill(
                                    text = if (isLive) "LIVE" else "IDLE",
                                    color = if (isLive) HudColors.Emerald else HudColors.TextMuted
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onLaunchLive(inst) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HudColors.Cyan,
                                        contentColor = Color(0xFF04121A)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("LIVE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                FilledTonalButton(
                                    onClick = { onLaunchForeground(inst) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("OPEN", fontSize = 12.sp)
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onStopInstance(inst) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.Stop, contentDescription = "Force Stop", tint = HudColors.Amber, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onClearData(inst) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.CleaningServices, contentDescription = "Clear Data", tint = HudColors.TextMuted, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { pendingDelete = inst }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = HudColors.Crimson, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = HudColors.SurfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "ADD APP TO NEXUSCLONE",
                    color = HudColors.Cyan,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search installed apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                val filtered = remember(hostApps, searchQuery) {
                    if (searchQuery.isBlank()) hostApps
                    else hostApps.filter {
                        it.appName.contains(searchQuery, ignoreCase = true) ||
                            it.packageName.contains(searchQuery, ignoreCase = true)
                    }
                }
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(HudColors.SurfaceElevated)
                                .clickable {
                                    showAddSheet = false
                                    if (app.alreadyClonedCount > 0) {
                                        pendingCoverApp = app
                                    } else {
                                        onCloneApp(app, false)
                                    }
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, color = HudColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${app.packageName} · v${app.versionName}",
                                    color = HudColors.TextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            if (app.alreadyClonedCount > 0) {
                                HudStatusPill("${app.alreadyClonedCount}x", HudColors.Cyan)
                            } else {
                                Icon(Icons.Default.Add, contentDescription = null, tint = HudColors.Cyan)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    pendingCoverApp?.let { app ->
        AlertDialog(
            onDismissRequest = { pendingCoverApp = null },
            containerColor = HudColors.SurfaceCard,
            title = { Text("Clone ${app.appName}") },
            text = {
                Text("This app already has ${app.alreadyClonedCount} instance(s). Do you want to add another isolated instance, or cover/upgrade all existing instances while keeping their data?")
            },
            confirmButton = {
                Button(onClick = {
                    pendingCoverApp = null
                    onCloneApp(app, false)
                }) { Text("Add Instance") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingCoverApp = null
                    onCloneApp(app, true)
                }) { Text("Cover / Upgrade") }
            }
        )
    }

    pendingDelete?.let { inst ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = HudColors.SurfaceCard,
            title = { Text("Delete ${inst.displayLabel}?") },
            text = { Text("This permanently removes this clone instance and its isolated app data.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteInstance(inst)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HudColors.Crimson)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TelemetryTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    HudCard(modifier = modifier, accentColor = color) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 12.dp)
        ) {
            Text(label, color = HudColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(2.dp))
            Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
    }
}
