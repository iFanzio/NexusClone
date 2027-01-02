package io.nexusclone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import io.nexusclone.data.BackupArchiveInfo
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.CloneProgressState
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.HostAppItem
import io.nexusclone.data.InstanceStatus
import io.nexusclone.data.LiveSessionState
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.ui.theme.NexusCheckbox
import io.nexusclone.ui.theme.NexusFocusRing
import io.nexusclone.ui.theme.NexusSlidingTabs
import io.nexusclone.ui.theme.NexusToggle
import io.nexusclone.ui.theme.nexusChipColors
import io.nexusclone.ui.theme.nexusTextFieldColors
import io.nexusclone.vault.CloneFileItem
import io.nexusclone.vault.CloneFileManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    clones: List<CloneInstance>,
    hostApps: List<HostAppItem>,
    liveSessions: Map<String, LiveSessionState>,
    controlsMode: ControlsMode,
    backups: List<BackupArchiveInfo>,
    cloneProgress: CloneProgressState? = null,
    initialSubTab: Int = 0,
    initialCloneKey: String? = null,
    onBulkCloneHostApp: (HostAppItem, Int) -> Unit,
    onInstallApkBulk: (Int) -> Unit,
    onInstallApkUrl: (String, Int, Boolean) -> Unit,
    onOpenDeltaDownload: () -> Unit,
    onCancelCloneProgress: () -> Unit,
    onUpdateAllClones: () -> Unit,
    onRenameClone: (CloneInstance, String) -> Unit,
    onBulkStartClones: (List<CloneInstance>) -> Unit,
    onBulkStopClones: (List<CloneInstance>) -> Unit,
    onBulkDeleteClones: (List<CloneInstance>) -> Unit,
    onStartLive: (CloneInstance) -> Unit,
    onLaunchForeground: (CloneInstance) -> Unit,
    onStopClone: (CloneInstance) -> Unit,
    onClearData: (CloneInstance) -> Unit,
    onDeleteClone: (CloneInstance) -> Unit,
    onOpenControlsSetup: () -> Unit,
    onImportFileToDir: (File, () -> Unit) -> Unit,
    onSyncFileToAllClones: (File, String, Boolean) -> Unit,
    onBulkDeleteFile: (String, Boolean, List<CloneInstance>) -> Unit,
    onCreateBackup: (List<CloneInstance>) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit
) {
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var selectedFilesCloneKey by remember(initialCloneKey) { mutableStateOf(initialCloneKey) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Online, 2=Starting, 3=Stopped
    var selectMode by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAddClonesDialog by remember { mutableStateOf(false) }
    var showApkCountDialog by remember { mutableStateOf(false) }
    var renameCloneTarget by remember { mutableStateOf<CloneInstance?>(null) }
    var confirmDeleteClone by remember { mutableStateOf<CloneInstance?>(null) }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val cloneCols = if (screenWidthDp >= 720) 3 else 2

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Clean Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", color = HudColors.HeadingInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HudColors.tokens.ghostBg,
                    border = BorderStroke(1.dp, HudColors.tokens.cardBorder),
                    modifier = Modifier.clickable(onClick = onOpenControlsSetup)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HudStatusPill(
                            text = if (controlsMode == ControlsMode.NONE) "Connect Controls" else controlsMode.label,
                            color = if (controlsMode == ControlsMode.NONE) HudColors.Crimson else HudColors.Emerald
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Smooth Sliding Segmented Sub-Nav: Clones | Files | Backups
            NexusSlidingTabs(
                tabs = listOf("Clones", "Files", "Backups"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )

            Spacer(Modifier.height(10.dp))

            when (subTab) {
                0 -> {
                    // Search with spring Focus Ring + Bulk Add Clones + APK
                    var searchFocused by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NexusFocusRing(
                            focused = searchFocused,
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search clones...", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = nexusTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { searchFocused = it.isFocused }
                            )
                        }
                        FishyPrimaryPillButton(
                            text = "+ Add",
                            onClick = {
                                if (controlsMode == ControlsMode.NONE) onOpenControlsSetup()
                                else showAddClonesDialog = true
                            }
                        )
                        FishyGhostPillButton(
                            text = "APK",
                            onClick = {
                                if (controlsMode == ControlsMode.NONE) onOpenControlsSetup()
                                else showApkCountDialog = true
                            }
                        )
                    }

                    if (cloneProgress != null) {
                        Spacer(Modifier.height(8.dp))
                        HudCard(modifier = Modifier.fillMaxWidth(), accentColor = HudColors.Cyan) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${cloneProgress.title} (${cloneProgress.current}/${cloneProgress.total})",
                                        color = HudColors.HeadingInk,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    FishyGhostPillButton(
                                        text = "Stop creating",
                                        onClick = onCancelCloneProgress,
                                        textColor = HudColors.Crimson
                                    )
                                }
                                if (cloneProgress.detail.isNotBlank()) {
                                    Text(cloneProgress.detail, color = HudColors.TextMuted, fontSize = 11.sp)
                                }
                                LinearProgressIndicator(
                                    progress = { (cloneProgress.current.toFloat() / cloneProgress.total.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }
                    }

                    if (clones.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        // Axiom Status Filter Pills (All / Online / Starting / Stopped)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val onlineCount = clones.count { liveSessions[it.instanceKey]?.instanceStatus == InstanceStatus.IN_GAME }
                            val startingCount = clones.count {
                                val st = liveSessions[it.instanceKey]?.instanceStatus
                                st == InstanceStatus.STARTING || st == InstanceStatus.JOINING
                            }
                            val stoppedCount = clones.count { !liveSessions.containsKey(it.instanceKey) }
                            listOf(
                                0 to "All (${clones.size})",
                                1 to "Online ($onlineCount)",
                                2 to "Starting ($startingCount)",
                                3 to "Stopped ($stoppedCount)"
                            ).forEach { (idx, lbl) ->
                                FilterChip(
                                    selected = statusFilter == idx,
                                    onClick = { statusFilter = idx },
                                    colors = nexusChipColors(),
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FishyGhostPillButton(
                                    text = if (selectMode) "Done" else "Select",
                                    onClick = {
                                        selectMode = !selectMode
                                        if (!selectMode) selectedKeys = emptySet()
                                    }
                                )
                                if (selectMode && selectedKeys.isNotEmpty()) {
                                    val chosen = clones.filter { it.instanceKey in selectedKeys }
                                    FishyPrimaryPillButton(
                                        text = "Start (${chosen.size})",
                                        onClick = {
                                            onBulkStartClones(chosen)
                                            selectMode = false
                                            selectedKeys = emptySet()
                                        }
                                    )
                                    FishyGhostPillButton(
                                        text = "Stop",
                                        onClick = {
                                            onBulkStopClones(chosen)
                                            selectMode = false
                                            selectedKeys = emptySet()
                                        }
                                    )
                                    FishyGhostPillButton(
                                        text = "Delete",
                                        textColor = HudColors.Crimson,
                                        onClick = {
                                            onBulkDeleteClones(chosen)
                                            selectMode = false
                                            selectedKeys = emptySet()
                                        }
                                    )
                                }
                            }
                            if (!selectMode) {
                                FishyGhostPillButton(
                                    text = "Update All",
                                    onClick = onUpdateAllClones
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val filtered = remember(clones, searchQuery, statusFilter, liveSessions) {
                        clones.filter { inst ->
                            val matchesSearch = searchQuery.isBlank() ||
                                inst.displayLabel.contains(searchQuery, true) ||
                                inst.packageName.contains(searchQuery, true)
                            val live = liveSessions[inst.instanceKey]
                            val matchesStatus = when (statusFilter) {
                                1 -> live?.instanceStatus == InstanceStatus.IN_GAME
                                2 -> live?.instanceStatus == InstanceStatus.STARTING || live?.instanceStatus == InstanceStatus.JOINING
                                3 -> live == null
                                else -> true
                            }
                            matchesSearch && matchesStatus
                        }
                    }

                    if (filtered.isEmpty()) {
                        HudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No clones match", color = HudColors.HeadingInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Tap + Add to clone 1 to 10 instances of Roblox or any app at once.",
                                    color = HudColors.TextMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(cloneCols),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 104.dp)
                    ) {
                            items(filtered, key = { it.instanceKey }) { inst ->
                                val live = liveSessions[inst.instanceKey]
                                CloneLibraryCard(
                                    instance = inst,
                                    live = live,
                                    selectMode = selectMode,
                                    isSelected = inst.instanceKey in selectedKeys,
                                    onToggleSelect = {
                                        selectedKeys = if (inst.instanceKey in selectedKeys) {
                                            selectedKeys - inst.instanceKey
                                        } else {
                                            selectedKeys + inst.instanceKey
                                        }
                                    },
                                    onStartLive = { onStartLive(inst) },
                                    onLaunchForeground = { onLaunchForeground(inst) },
                                    onRename = { renameCloneTarget = inst },
                                    onOpenFiles = {
                                        selectedFilesCloneKey = inst.instanceKey
                                        subTab = 1
                                    },
                                    onStop = { onStopClone(inst) },
                                    onClearData = { onClearData(inst) },
                                    onDelete = { confirmDeleteClone = inst }
                                )
                            }
                        }
                    }
                }

                1 -> ExecutorFilesSubTab(
                    clones = clones,
                    initialCloneKey = selectedFilesCloneKey,
                    onImportFileToDir = onImportFileToDir,
                    onSyncFileToAllClones = onSyncFileToAllClones,
                    onBulkDeleteFile = onBulkDeleteFile
                )

                else -> BackupsSubTab(
                    clones = clones,
                    backups = backups,
                    onCreateBackup = onCreateBackup,
                    onRestoreBackup = onRestoreBackup,
                    onDeleteBackup = onDeleteBackup
                )
            }
        }
    }

    if (showAddClonesDialog) {
        BulkAddClonesDialog(
            hostApps = hostApps,
            onDismiss = { showAddClonesDialog = false },
            onConfirm = { app, qty ->
                showAddClonesDialog = false
                onBulkCloneHostApp(app, qty)
            }
        )
    }

    if (showApkCountDialog) {
        var qty by remember { mutableIntStateOf(1) }
        var apkUrl by remember { mutableStateOf("") }
        var updateExisting by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showApkCountDialog = false },
            title = { Text("Install APK / Direct Link", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Clone slots to install into:", fontSize = 12.sp, color = HudColors.TextMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 2, 3, 4, 5, 8).forEach { n ->
                            FilterChip(
                                selected = qty == n,
                                onClick = { qty = n },
                                colors = nexusChipColors(),
                                label = { Text("${n}×") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = apkUrl,
                        onValueChange = { apkUrl = it },
                        label = { Text("Link to an APK (GitHub / direct URL)") },
                        placeholder = { Text("https://.../app.apk", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = nexusTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Update existing clones in-place", fontSize = 12.sp, color = HudColors.TextPrimary)
                        NexusToggle(checked = updateExisting, onCheckedChange = { updateExisting = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyGhostPillButton(
                            text = "Get Delta",
                            onClick = {
                                showApkCountDialog = false
                                onOpenDeltaDownload()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FishyGhostPillButton(
                            text = "Pick File",
                            onClick = {
                                showApkCountDialog = false
                                onInstallApkBulk(qty)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = apkUrl.trim().startsWith("http"),
                    onClick = {
                        showApkCountDialog = false
                        onInstallApkUrl(apkUrl.trim(), qty, updateExisting)
                    }
                ) { Text("Download & Install") }
            },
            dismissButton = {
                TextButton(onClick = { showApkCountDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameCloneTarget?.let { inst ->
        var newName by remember(inst.instanceKey) { mutableStateOf(inst.customName) }
        AlertDialog(
            onDismissRequest = { renameCloneTarget = null },
            title = { Text("Rename Session", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Leave empty to use default slot name (${inst.appName} #${inst.userId + 1}).",
                        fontSize = 12.sp,
                        color = HudColors.TextMuted
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Custom Name") },
                        placeholder = { Text("e.g. Main Farm, Alt 1...") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = nexusTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    renameCloneTarget = null
                    onRenameClone(inst, newName)
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameCloneTarget = null }) { Text("Cancel") }
            }
        )
    }

    confirmDeleteClone?.let { inst ->
        AlertDialog(
            onDismissRequest = { confirmDeleteClone = null },
            title = { Text("Delete ${inst.displayLabel}?", fontWeight = FontWeight.Bold) },
            text = { Text("This permanently removes the clone and its isolated data.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteClone = null
                    onDeleteClone(inst)
                }) { Text("Delete", color = HudColors.Crimson) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteClone = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CloneLibraryCard(
    instance: CloneInstance,
    live: LiveSessionState?,
    selectMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onStartLive: () -> Unit,
    onLaunchForeground: () -> Unit,
    onRename: () -> Unit,
    onOpenFiles: () -> Unit,
    onStop: () -> Unit,
    onClearData: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val iconBmp = remember(instance.icon) {
        runCatching { instance.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
    }
    HudCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (selectMode) Modifier.clickable(onClick = onToggleSelect) else Modifier),
        accentColor = if (isSelected) HudColors.Cyan else HudColors.BorderSubtle
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectMode) {
                    NexusCheckbox(checked = isSelected, onCheckedChange = { onToggleSelect() })
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(HudColors.tokens.inputBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (iconBmp != null) {
                            Image(iconBmp, contentDescription = instance.displayLabel, modifier = Modifier.size(32.dp))
                        } else {
                            Text(instance.appName.take(1).uppercase(), color = HudColors.HeadingInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        instance.displayLabel,
                        color = HudColors.HeadingInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HudStatusPill(
                        text = if (live != null) {
                            if (live.memoryMb > 0) "Live · ${live.memoryMb} MB" else live.instanceStatus.label
                        } else "Slot #${instance.userId + 1}",
                        color = if (live != null) HudColors.Emerald else HudColors.TextSubtle
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.MoreVert, "Session menu", tint = HudColors.TextMuted, modifier = Modifier.size(17.dp))
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)) },
                            onClick = { menuExpanded = false; onRename() }
                        )
                        DropdownMenuItem(
                            text = { Text("Open Foreground") },
                            leadingIcon = { Icon(Icons.Default.Launch, null, modifier = Modifier.size(16.dp)) },
                            onClick = { menuExpanded = false; onLaunchForeground() }
                        )
                        DropdownMenuItem(
                            text = { Text("Executor Files") },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp)) },
                            onClick = { menuExpanded = false; onOpenFiles() }
                        )
                        DropdownMenuItem(
                            text = { Text("Stop Session") },
                            leadingIcon = { Icon(Icons.Default.Stop, null, tint = HudColors.Amber, modifier = Modifier.size(16.dp)) },
                            onClick = { menuExpanded = false; onStop() }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear App Data") },
                            leadingIcon = { Icon(Icons.Default.CleaningServices, null, modifier = Modifier.size(16.dp)) },
                            onClick = { menuExpanded = false; onClearData() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Session", color = HudColors.Crimson) },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = HudColors.Crimson, modifier = Modifier.size(16.dp)) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }

            FishyPrimaryPillButton(
                text = if (live != null) "Live" else "Launch",
                onClick = onStartLive,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Tv, null, tint = HudColors.OnPrimary, modifier = Modifier.size(14.dp)) }
            )
        }
    }
}

@Composable
private fun BulkAddClonesDialog(
    hostApps: List<HostAppItem>,
    onDismiss: () -> Unit,
    onConfirm: (HostAppItem, Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<HostAppItem?>(hostApps.firstOrNull()) }
    var count by remember { mutableIntStateOf(1) }

    val filtered = remember(hostApps, query) {
        if (query.isBlank()) hostApps
        else hostApps.filter { it.appName.contains(query, true) || it.packageName.contains(query, true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Clones", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("How many clones to create at once:", fontSize = 12.sp, color = HudColors.TextMuted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3, 4, 5, 6, 8, 10).forEach { n ->
                        FilterChip(
                            selected = count == n,
                            onClick = { count = n },
                            label = { Text("${n}×", fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isSel = selectedApp?.packageName == app.packageName
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) HudColors.tokens.btnMid.copy(alpha = 0.18f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedApp = app }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                    Text(
                                        if (app.alreadyClonedCount > 0) "${app.alreadyClonedCount} cloned" else "Not cloned yet",
                                        fontSize = 11.sp,
                                        color = HudColors.TextMuted
                                    )
                                }
                                if (isSel) HudStatusPill("Selected", HudColors.Emerald)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedApp != null,
                onClick = { selectedApp?.let { onConfirm(it, count) } }
            ) { Text("Clone ${count}×") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ExecutorFilesSubTab(
    clones: List<CloneInstance>,
    initialCloneKey: String?,
    onImportFileToDir: (File, () -> Unit) -> Unit,
    onSyncFileToAllClones: (File, String, Boolean) -> Unit,
    onBulkDeleteFile: (String, Boolean, List<CloneInstance>) -> Unit
) {
    val context = LocalContext.current
    var selectedCloneKey by remember(clones, initialCloneKey) {
        mutableStateOf(
            initialCloneKey?.takeIf { k -> clones.any { it.instanceKey == k } }
                ?: clones.firstOrNull()?.instanceKey
        )
    }
    val selectedClone = clones.find { it.instanceKey == selectedCloneKey }
    var useExternal by remember { mutableStateOf(true) }
    var currentDir by remember(selectedCloneKey, useExternal) {
        mutableStateOf(
            selectedClone?.let {
                if (useExternal) CloneFileManager.getDeltaAutoexecDir(it.userId)
                else CloneFileManager.getInternalRoot(it.packageName, it.userId)
            }
        )
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    val items = remember(currentDir, refreshTick) {
        currentDir?.let { CloneFileManager.listFiles(it) } ?: emptyList()
    }

    var editingFile by remember { mutableStateOf<File?>(null) }
    var editingText by remember { mutableStateOf("") }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("script.lua") }
    var newFileContent by remember { mutableStateOf("") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<CloneFileItem?>(null) }

    LaunchedEffect(initialCloneKey) {
        if (initialCloneKey != null && clones.any { it.instanceKey == initialCloneKey }) {
            selectedCloneKey = initialCloneKey
        }
    }

    if (selectedClone == null) {
        HudCard(modifier = Modifier.fillMaxWidth()) {
            Text("Clone Roblox first to access Autoexecute, Workspace & Configs.", color = HudColors.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(18.dp))
        }
        return
    }

    val rootBase = if (useExternal) CloneFileManager.getExternalRoot(selectedClone.userId)
    else CloneFileManager.getInternalRoot(selectedClone.packageName, selectedClone.userId)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        // Clone selector row
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            clones.forEach { c ->
                FilterChip(
                    selected = c.instanceKey == selectedCloneKey,
                    onClick = { selectedCloneKey = c.instanceKey },
                    label = { Text(c.displayLabel, fontSize = 11.sp) }
                )
            }
        }

        // Quick Executor Shortcuts: Autoexecute | Workspace | Configs | External | Internal
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = currentDir?.name.equals("Autoexecute", true) || currentDir?.name.equals("autoexec", true),
                onClick = {
                    useExternal = true
                    currentDir = CloneFileManager.getDeltaAutoexecDir(selectedClone.userId)
                },
                label = { Text("Autoexecute", fontSize = 11.sp) }
            )
            FilterChip(
                selected = currentDir?.name.equals("Workspace", true),
                onClick = {
                    useExternal = true
                    currentDir = CloneFileManager.getExecutorWorkspaceDir(selectedClone.userId)
                },
                label = { Text("Workspace", fontSize = 11.sp) }
            )
            FilterChip(
                selected = currentDir?.name.equals("Configs", true),
                onClick = {
                    useExternal = true
                    currentDir = CloneFileManager.getExecutorConfigsDir(selectedClone.userId)
                },
                label = { Text("Configs", fontSize = 11.sp) }
            )
            FilterChip(
                selected = useExternal && currentDir?.canonicalPath == rootBase.canonicalPath,
                onClick = {
                    useExternal = true
                    currentDir = CloneFileManager.getExternalRoot(selectedClone.userId)
                },
                label = { Text("External", fontSize = 11.sp) }
            )
            FilterChip(
                selected = !useExternal,
                onClick = {
                    useExternal = false
                    currentDir = CloneFileManager.getInternalRoot(selectedClone.packageName, selectedClone.userId)
                },
                label = { Text("Internal", fontSize = 11.sp) }
            )
        }

        // Current Path & Actions
        HudCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = {
                            val cur = currentDir
                            if (cur != null && cur.canonicalPath != rootBase.canonicalPath) {
                                cur.parentFile?.let { currentDir = it }
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.ArrowUpward, "Up", tint = HudColors.HeadingInk, modifier = Modifier.size(16.dp))
                    }
                    val rel = currentDir?.canonicalPath?.removePrefix(rootBase.canonicalPath)?.ifBlank { "/" } ?: "/"
                    Text(rel, color = HudColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row {
                    IconButton(onClick = { showNewFileDialog = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.NoteAdd, "New script", tint = HudColors.Emerald, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.CreateNewFolder, "New folder", tint = HudColors.Violet, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = { currentDir?.let { dir -> onImportFileToDir(dir) { refreshTick++ } } },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.UploadFile, "Import file", tint = HudColors.Cyan, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    HudCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Folder is empty. Tap + above to create a Lua script or import configs.",
                            color = HudColors.TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(items, key = { it.path }) { item ->
                    val file = File(item.path)
                    val relPath = file.canonicalPath.removePrefix(rootBase.canonicalPath).trimStart(File.separatorChar)
                    HudCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (item.isDirectory) {
                                    currentDir = file
                                } else {
                                    CloneFileManager.readTextFile(item.path).onSuccess { content ->
                                        editingFile = file
                                        editingText = content
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (item.isDirectory) Icons.Default.Folder
                                    else if (item.name.endsWith(".lua", true) || item.name.endsWith(".json", true)) Icons.Default.Code
                                    else Icons.Default.Description,
                                    null,
                                    tint = if (item.isDirectory) HudColors.Amber else HudColors.Cyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(item.name, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(
                                        if (item.isDirectory) "Folder" else "${(item.sizeBytes / 1024.0).let { if (it < 1) "${item.sizeBytes} B" else String.format(Locale.US, "%.1f KB", it) }}",
                                        color = HudColors.TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Row {
                                if (!item.isDirectory && clones.size > 1) {
                                    IconButton(
                                        onClick = { onSyncFileToAllClones(file, relPath, useExternal) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.CloudSync, "Sync to all clones", tint = HudColors.Emerald, modifier = Modifier.size(17.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { deleteCandidate = item },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Delete, "Delete", tint = HudColors.Crimson, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Bulk Delete Dialog (checks if other clones also have this exact script!)
    deleteCandidate?.let { item ->
        val file = File(item.path)
        val relPath = file.canonicalPath.removePrefix(rootBase.canonicalPath).trimStart(File.separatorChar)
        val matchingClones = remember(item.path, clones) {
            CloneFileManager.findMatchingClones(relPath, useExternal, clones)
        }
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete ${item.name}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (matchingClones.size > 1)
                        "This file also exists in ${matchingClones.size - 1} other clone(s). Delete from this clone only or from all ${matchingClones.size} clones?"
                    else
                        "Permanently delete ${item.name} from ${selectedClone.displayLabel}?"
                )
            },
            confirmButton = {
                if (matchingClones.size > 1) {
                    TextButton(onClick = {
                        deleteCandidate = null
                        onBulkDeleteFile(relPath, useExternal, matchingClones)
                        refreshTick++
                    }) { Text("Delete All (${matchingClones.size})", color = HudColors.Crimson) }
                } else {
                    TextButton(onClick = {
                        deleteCandidate = null
                        CloneFileManager.deletePath(item.path)
                        refreshTick++
                    }) { Text("Delete", color = HudColors.Crimson) }
                }
            },
            dismissButton = {
                Row {
                    if (matchingClones.size > 1) {
                        TextButton(onClick = {
                            deleteCandidate = null
                            CloneFileManager.deletePath(item.path)
                            refreshTick++
                        }) { Text("This Clone Only") }
                    }
                    TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
                }
            }
        )
    }

    editingFile?.let { file ->
        AlertDialog(
            onDismissRequest = { editingFile = null },
            title = { Text(file.name, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    file.parentFile?.let { CloneFileManager.writeTextFile(it, file.name, editingText) }
                    editingFile = null
                    refreshTick++
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingFile = null }) { Text("Cancel") }
            }
        )
    }

    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("New Script / Config", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        label = { Text("File name (e.g. farm.lua)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newFileContent,
                        onValueChange = { newFileContent = it },
                        label = { Text("Content") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val dir = currentDir
                    if (dir != null && newFileName.isNotBlank()) {
                        CloneFileManager.writeTextFile(dir, newFileName, newFileContent)
                        newFileName = "script.lua"
                        newFileContent = ""
                        showNewFileDialog = false
                        refreshTick++
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Folder", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val dir = currentDir
                    if (dir != null && newFolderName.isNotBlank()) {
                        CloneFileManager.createFolder(dir, newFolderName)
                        newFolderName = ""
                        showNewFolderDialog = false
                        refreshTick++
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BackupsSubTab(
    clones: List<CloneInstance>,
    backups: List<BackupArchiveInfo>,
    onCreateBackup: (List<CloneInstance>) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit
) {
    val fmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        FishyPrimaryPillButton(
            text = "Backup All Clones (${clones.size})",
            onClick = { onCreateBackup(clones) },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Save, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            if (backups.isEmpty()) {
                item {
                    HudCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No backup archives yet.", color = HudColors.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(backups, key = { it.filePath }) { b ->
                    HudCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.fileName, color = HudColors.HeadingInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "${String.format(Locale.US, "%.2f MB", b.sizeBytes / (1024.0 * 1024.0))} · ${fmt.format(Date(b.createdAtMs))}",
                                    color = HudColors.TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Row {
                                IconButton(onClick = { onRestoreBackup(b.filePath) }) {
                                    Icon(Icons.Default.Restore, "Restore", tint = HudColors.Emerald)
                                }
                                IconButton(onClick = { onDeleteBackup(b.filePath) }) {
                                    Icon(Icons.Default.Delete, "Delete", tint = HudColors.Crimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
