package io.nexusclone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.HostAppItem
import io.nexusclone.data.LiveSessionState
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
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
    onCopyDiagnostics: () -> Unit,
    onConnectRootQuick: () -> Unit,
    onConnectShizukuQuick: () -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var showControlsRequiredDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterQuery by remember { mutableStateOf("") }
    var pendingCoverApp by remember { mutableStateOf<HostAppItem?>(null) }
    var pendingDelete by remember { mutableStateOf<CloneInstance?>(null) }

    val visibleClones = remember(clones, filterQuery) {
        if (filterQuery.isBlank()) clones
        else clones.filter {
            it.displayLabel.contains(filterQuery, ignoreCase = true) ||
                it.packageName.contains(filterQuery, ignoreCase = true)
        }
    }

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Frosted Pill Header (inspired by fishyhub.online/games)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x99E2E6EC))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.verticalGradient(listOf(HudColors.ArtTop, HudColors.ArtBottom))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("N", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "NexusClone",
                            color = HudColors.HeadingInk,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${clones.size} clones · ${liveSessions.size} live · ${freeRamMb} MB free",
                            color = HudColors.TextSubtle,
                            fontSize = 11.sp
                        )
                    }
                }
                Row {
                    IconButton(onClick = onOpenLogs, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = "Logs", tint = HudColors.HeadingInk, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onCopyDiagnostics, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.BugReport, contentDescription = "Diagnostics", tint = HudColors.HeadingInk, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = HudColors.HeadingInk, modifier = Modifier.size(19.dp))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Page Heading + Controls Bridge status row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Dashboard",
                        color = HudColors.HeadingInk,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    HudStatusPill(
                        text = if (controlsMode == ControlsMode.NONE) {
                            "Controls disconnected · tap to connect"
                        } else {
                            "${controlsMode.label} connected"
                        },
                        color = if (controlsMode == ControlsMode.NONE) HudColors.Amber else HudColors.Emerald,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clickable { onOpenControls() }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FishyGhostPillButton(
                        text = "APK",
                        onClick = {
                            if (controlsMode == ControlsMode.NONE) showControlsRequiredDialog = true
                            else onPickApkFile()
                        },
                        leadingIcon = { Icon(Icons.Default.FolderOpen, null, tint = HudColors.tokens.ghostText, modifier = Modifier.size(15.dp)) }
                    )
                    FishyPrimaryPillButton(
                        text = "Clone",
                        onClick = {
                            if (controlsMode == ControlsMode.NONE) showControlsRequiredDialog = true
                            else showAddSheet = true
                        },
                        leadingIcon = { Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Frosted Search Bar (matches .games-search)
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Search clones...", color = HudColors.TextSubtle, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = HudColors.TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xB8E2E6EC),
                    unfocusedContainerColor = Color(0xA8E2E6EC),
                    focusedBorderColor = HudColors.Violet,
                    unfocusedBorderColor = Color(0x1F23253A),
                    focusedTextColor = HudColors.TextPrimary,
                    unfocusedTextColor = HudColors.TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (isBusy) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = HudColors.BtnPrimaryMid)
                    Spacer(Modifier.width(8.dp))
                    Text("Updating virtual container...", color = HudColors.TextMuted, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(12.dp))

            if (visibleClones.isEmpty()) {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "No clones yet",
                            color = HudColors.HeadingInk,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Tap Clone above to add Roblox or any installed app into an isolated container.",
                            color = HudColors.TextMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                // 2-Column Frosted Tile Grid (matching fishyhub.online/games .game-tile)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(visibleClones, key = { it.instanceKey }) { inst ->
                        val isLive = liveSessions.containsKey(inst.instanceKey)
                        HudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                // Dark Indigo-Slate Rounded Art Tile (.game-art)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(88.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(HudColors.ArtTop, HudColors.ArtBottom)
                                            )
                                        )
                                        .clickable { onLaunchLive(inst) }
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "Slot #${inst.userId + 1}",
                                        color = Color(0xCCDFE4EC),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.align(Alignment.TopStart)
                                    )
                                    Text(
                                        text = inst.appName.take(2).uppercase(),
                                        color = Color.White,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                    if (inst.isRobloxVariant) {
                                        Text(
                                            text = "Roblox",
                                            color = Color(0xFF8BE2A8),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.align(Alignment.BottomEnd)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    text = inst.displayLabel,
                                    color = HudColors.HeadingInk,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "v${inst.versionName}",
                                    color = HudColors.TextSubtle,
                                    fontSize = 11.sp
                                )

                                Spacer(Modifier.height(4.dp))

                                HudStatusPill(
                                    text = if (isLive) "Live & Running" else "Ready",
                                    color = if (isLive) HudColors.Emerald else HudColors.DotIdle
                                )

                                Spacer(Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(HudColors.ArtTop, HudColors.ArtBottom)
                                                )
                                            )
                                            .border(1.dp, Color(0x38FFFFFF), RoundedCornerShape(12.dp))
                                            .clickable { onLaunchLive(inst) }
                                            .padding(horizontal = 8.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Live",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xB8E4E8EE))
                                            .border(1.dp, Color(0x1F0F1B2D), RoundedCornerShape(12.dp))
                                            .clickable { onLaunchForeground(inst) }
                                            .padding(horizontal = 8.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Open",
                                            color = Color(0xFF1B2A40),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    IconButton(onClick = { onStopInstance(inst) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Stop, "Stop", tint = HudColors.Amber, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onClearData(inst) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.CleaningServices, "Clear", tint = HudColors.TextMuted, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { pendingDelete = inst }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Delete, "Delete", tint = HudColors.Crimson, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showControlsRequiredDialog) {
        AlertDialog(
            onDismissRequest = { showControlsRequiredDialog = false },
            containerColor = HudColors.DialogBg,
            title = { Text("Connect Controls First", color = HudColors.HeadingInk) },
            text = {
                Text(
                    "Connect Root (su), Shizuku, or Wireless ADB before cloning so Live Virtual Displays, touch input, and Auto Clicker work immediately on this device.",
                    color = HudColors.TextMuted,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FishyGhostPillButton("Root (su)", onClick = {
                        showControlsRequiredDialog = false
                        onConnectRootQuick()
                    })
                    FishyPrimaryPillButton("Shizuku", onClick = {
                        showControlsRequiredDialog = false
                        onConnectShizukuQuick()
                    })
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showControlsRequiredDialog = false
                    onOpenControls()
                }) { Text("More Setup") }
            }
        )
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = HudColors.DialogBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "Clone an installed app",
                    color = HudColors.HeadingInk,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search installed apps...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        HudCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showAddSheet = false
                                    if (app.alreadyClonedCount > 0) {
                                        pendingCoverApp = app
                                    } else {
                                        onCloneApp(app, false)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, color = HudColors.HeadingInk, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${app.packageName} · v${app.versionName}",
                                        color = HudColors.TextSubtle,
                                        fontSize = 11.sp
                                    )
                                }
                                if (app.alreadyClonedCount > 0) {
                                    HudStatusPill("${app.alreadyClonedCount} cloned", HudColors.Emerald)
                                } else {
                                    Icon(Icons.Default.Add, null, tint = HudColors.BtnPrimaryMid)
                                }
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
            containerColor = Color(0xFFF0F3F7),
            title = { Text("Clone ${app.appName}", color = HudColors.HeadingInk) },
            text = {
                Text(
                    "This app already has ${app.alreadyClonedCount} instance(s). Add another isolated slot, or upgrade existing slots while keeping their data?",
                    color = HudColors.TextMuted
                )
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
            containerColor = Color(0xFFF0F3F7),
            title = { Text("Delete ${inst.displayLabel}?", color = HudColors.HeadingInk) },
            text = { Text("This permanently removes this clone slot and its sandboxed data.", color = HudColors.TextMuted) },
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
