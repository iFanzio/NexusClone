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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.asImageBitmap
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
import io.nexusclone.data.LiveSessionState
import io.nexusclone.ui.theme.AxiomPillChip
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.NexusAxiomTab
import io.nexusclone.ui.theme.NexusDashedSlotCard
import io.nexusclone.ui.theme.NexusIconBadge
import io.nexusclone.ui.theme.NexusTagBadge
import io.nexusclone.ui.theme.NexusToggle
import io.nexusclone.ui.theme.NexusUnifiedPanel
import io.nexusclone.ui.theme.nexusTextFieldColors
import io.nexusclone.vault.CloneFileItem
import io.nexusclone.vault.CloneFileManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 1:1 Axiom `Library` page:
 * - Apps tab: Upload APK dashed dropzone + Add from Link + Delta (#1 Recommended) + Arceus X (#2) + Installed Host Apps
 * - Executor Files tab: Autoexecute / Workspace / Configs + Sync to All + Bulk Delete
 * - Backups tab: Create / Restore / Delete snapshots
 */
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
    var apkUrl by remember { mutableStateOf("") }
    var apkQty by remember { mutableIntStateOf(1) }
    var updateExisting by remember { mutableStateOf(false) }
    var showHostPicker by remember { mutableStateOf(false) }

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Exact Axiom Icon Tabs: Apps | Executor Files | Backups
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NexusAxiomTab(Icons.Default.Apps, "Apps", subTab == 0, onClick = { subTab = 0 })
                NexusAxiomTab(Icons.Default.FolderOpen, "Executor Files", subTab == 1, onClick = { subTab = 1 })
                NexusAxiomTab(Icons.Default.Restore, "Backups", subTab == 2, badgeCount = backups.size.takeIf { it > 0 }, onClick = { subTab = 2 })
            }

            if (cloneProgress != null) {
                Spacer(Modifier.height(10.dp))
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
                            FishyGhostPillButton("Stop creating", onClick = onCancelCloneProgress, textColor = HudColors.Crimson)
                        }
                        if (cloneProgress.detail.isNotBlank()) {
                            Text(cloneProgress.detail, color = HudColors.TextMuted, fontSize = 11.sp)
                        }
                        LinearProgressIndicator(
                            progress = { (cloneProgress.current.toFloat() / cloneProgress.total.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = HudColors.Cyan,
                            trackColor = HudColors.tokens.inputBg,
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp))
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            when (subTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        // Section 1: Add your own app (Upload APK dashed dropzone + Add from Link)
                        item {
                            Text("Add your own app", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            NexusDashedSlotCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    if (controlsMode == ControlsMode.NONE) onOpenControlsSetup()
                                    else onInstallApkBulk(apkQty)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        NexusIconBadge(Icons.Default.UploadFile, HudColors.Cyan)
                                        Column {
                                            Text("Upload an APK", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Text("Pick a local .apk to install into ${apkQty}× slot(s)", color = HudColors.TextMuted, fontSize = 11.sp)
                                        }
                                    }
                                    FishyGhostPillButton("Upload file", onClick = {
                                        if (controlsMode == ControlsMode.NONE) onOpenControlsSetup()
                                        else onInstallApkBulk(apkQty)
                                    })
                                }
                            }
                        }

                        // Add an app from a link (GitHub / GoFile / Direct HTTPS)
                        item {
                            NexusUnifiedPanel {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        NexusIconBadge(Icons.Default.Link, HudColors.Emerald)
                                        Column {
                                            Text("Add an app from a link", color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Text("GitHub, GoFile or a direct HTTPS APK link.", color = HudColors.TextMuted, fontSize = 11.sp)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = apkUrl,
                                        onValueChange = { apkUrl = it },
                                        placeholder = { Text("https://.../app.apk", fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = nexusTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Slots:", color = HudColors.TextMuted, fontSize = 11.sp)
                                        listOf(1, 2, 3, 4, 5, 8).forEach { n ->
                                            AxiomPillChip("${n}×", apkQty == n, onClick = { apkQty = n })
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Update existing clones in-place", color = HudColors.TextMuted, fontSize = 11.sp)
                                        NexusToggle(checked = updateExisting, onCheckedChange = { updateExisting = it })
                                    }
                                    FishyPrimaryPillButton(
                                        text = if (updateExisting) "Download & Update All" else "Add app (${apkQty}×)",
                                        enabled = apkUrl.trim().startsWith("http"),
                                        onClick = { onInstallApkUrl(apkUrl.trim(), apkQty, updateExisting) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Section 2: Apps for new sessions (Delta #1 Recommended, Arceus X #2, Installed Host Apps)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Apps for new sessions", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                FishyGhostPillButton("Clone Installed App", onClick = {
                                    if (controlsMode == ControlsMode.NONE) onOpenControlsSetup()
                                    else showHostPicker = true
                                })
                            }
                            Spacer(Modifier.height(8.dp))
                            NexusUnifiedPanel {
                                // #1 Recommended: Delta
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NexusIconBadge(Icons.Default.CloudDownload, HudColors.Emerald)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Delta", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            NexusTagBadge("#1 Recommended", HudColors.Emerald)
                                        }
                                        Text("Official Android executor · Sessions ${clones.size}", color = HudColors.TextMuted, fontSize = 11.sp)
                                    }
                                    FishyGhostPillButton("Get newest", onClick = onOpenDeltaDownload)
                                }

                                HorizontalDivider(color = HudColors.BorderSubtle)

                                // Update all existing clones from installed host app
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NexusIconBadge(Icons.Default.Apps, HudColors.Cyan)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Update installed clones", color = HudColors.HeadingInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Text("Covers all ${clones.size} clone(s) with latest host APK · logins stay", color = HudColors.TextMuted, fontSize = 11.sp)
                                    }
                                    FishyPrimaryPillButton("Update all", enabled = clones.isNotEmpty(), onClick = onUpdateAllClones)
                                }
                            }
                        }

                        // Installed Roblox / Host Apps quick list
                        if (hostApps.isNotEmpty()) {
                            item {
                                Text("Installed on this phone", color = HudColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                NexusUnifiedPanel {
                                    hostApps.take(6).forEachIndexed { idx, app ->
                                        if (idx > 0) HorizontalDivider(color = HudColors.BorderSubtle)
                                        val iconBmp = remember(app.icon) {
                                            runCatching { app.icon?.toBitmap(72, 72)?.asImageBitmap() }.getOrNull()
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (iconBmp != null) {
                                                Image(iconBmp, contentDescription = app.appName, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)))
                                            } else {
                                                NexusIconBadge(Icons.Default.Apps, HudColors.TextMuted)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(app.appName, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("v${app.versionName} · ${app.alreadyClonedCount} cloned", color = HudColors.TextMuted, fontSize = 11.sp)
                                            }
                                            FishyGhostPillButton("+ Clone ${apkQty}×", onClick = {
                                                if (controlsMode == ControlsMode.NONE) onOpenControlsSetup()
                                                else onBulkCloneHostApp(app, apkQty)
                                            })
                                        }
                                    }
                                }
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

    if (showHostPicker) {
        var search by remember { mutableStateOf("") }
        var qty by remember { mutableIntStateOf(1) }
        val filtered = remember(hostApps, search) {
            if (search.isBlank()) hostApps else hostApps.filter { it.appName.contains(search, true) || it.packageName.contains(search, true) }
        }
        AlertDialog(
            onDismissRequest = { showHostPicker = false },
            title = { Text("Create Sessions", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Count:", color = HudColors.TextMuted, fontSize = 11.sp)
                        listOf(1, 2, 3, 4, 5, 8, 10).forEach { n ->
                            AxiomPillChip("${n}×", qty == n, onClick = { qty = n })
                        }
                    }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search installed apps...") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = nexusTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(240.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HudColors.tokens.inputBg)
                                    .clickable {
                                        showHostPicker = false
                                        onBulkCloneHostApp(app, qty)
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(app.packageName, color = HudColors.TextSubtle, fontSize = 10.sp, maxLines = 1)
                                }
                                NexusTagBadge("${qty}×", HudColors.Cyan)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHostPicker = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun ExecutorFilesSubTab(
    clones: List<CloneInstance>,
    initialCloneKey: String?,
    onImportFileToDir: (File, () -> Unit) -> Unit,
    onSyncFileToAllClones: (File, String, Boolean) -> Unit,
    onBulkDeleteFile: (String, Boolean, List<CloneInstance>) -> Unit
) {
    var selectedClone by remember(clones, initialCloneKey) {
        mutableStateOf(
            clones.find { it.instanceKey == initialCloneKey }
                ?: clones.firstOrNull { it.isRobloxVariant }
                ?: clones.firstOrNull()
        )
    }
    var useExternal by remember { mutableStateOf(true) }
    var currentDir by remember { mutableStateOf<File?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var editingFile by remember { mutableStateOf<File?>(null) }
    var editingText by remember { mutableStateOf("") }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedClone, useExternal) {
        val c = selectedClone
        currentDir = if (c == null) null else {
            if (useExternal) CloneFileManager.getDeltaAutoexecDir(c.userId)
            else CloneFileManager.getInternalRoot(c.packageName, c.userId)
        }
    }

    val rootDir = remember(selectedClone, useExternal) {
        selectedClone?.let {
            if (useExternal) CloneFileManager.getExternalRoot(it.userId)
            else CloneFileManager.getInternalRoot(it.packageName, it.userId)
        }
    }

    val entries: List<CloneFileItem> = remember(currentDir, refreshTick) {
        currentDir?.let { CloneFileManager.listFiles(it) } ?: emptyList()
    }

    if (clones.isEmpty()) {
        HudCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No clones installed", color = HudColors.HeadingInk, fontWeight = FontWeight.Bold)
                Text("Create a clone first to browse its Autoexecute, Workspace & Configs.", color = HudColors.TextMuted, fontSize = 12.sp)
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Clone selector chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            clones.forEach { c ->
                AxiomPillChip(c.displayLabel, selectedClone?.instanceKey == c.instanceKey, onClick = { selectedClone = c })
            }
        }

        // Executor Quick Folder Shortcuts
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AxiomPillChip("Autoexec", useExternal && currentDir?.name.equals("Autoexecute", true), onClick = {
                useExternal = true
                selectedClone?.let { currentDir = CloneFileManager.getDeltaAutoexecDir(it.userId) }
            })
            AxiomPillChip("Workspace", useExternal && currentDir?.name.equals("Workspace", true), onClick = {
                useExternal = true
                selectedClone?.let { currentDir = CloneFileManager.getExecutorWorkspaceDir(it.userId) }
            })
            AxiomPillChip("Configs", useExternal && currentDir?.name.equals("Configs", true), onClick = {
                useExternal = true
                selectedClone?.let { currentDir = CloneFileManager.getExecutorConfigsDir(it.userId) }
            })
            AxiomPillChip("External", useExternal && currentDir == rootDir, onClick = {
                useExternal = true
                selectedClone?.let { currentDir = CloneFileManager.getExternalRoot(it.userId) }
            })
            AxiomPillChip("Internal", !useExternal, onClick = {
                useExternal = false
                selectedClone?.let { currentDir = CloneFileManager.getInternalRoot(it.packageName, it.userId) }
            })
        }

        // Toolbar: Up | + Script | + Folder | Import
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FishyGhostPillButton("Up", onClick = {
                val p = currentDir?.parentFile
                if (p != null && rootDir != null && p.absolutePath.startsWith(rootDir.absolutePath)) {
                    currentDir = p
                }
            })
            FishyPrimaryPillButton("+ Script", onClick = { showNewFileDialog = true }, modifier = Modifier.weight(1f))
            FishyGhostPillButton("+ Folder", onClick = { showNewFolderDialog = true })
            FishyGhostPillButton("Import", onClick = {
                currentDir?.let { dir -> onImportFileToDir(dir) { refreshTick++ } }
            })
        }

        statusBanner?.let { msg ->
            Text(msg, color = HudColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
            if (entries.isEmpty()) {
                item {
                    NexusDashedSlotCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Folder is empty — tap + Script or Import to add scripts.", color = HudColors.TextMuted, fontSize = 12.sp)
                    }
                }
            } else {
                item {
                    NexusUnifiedPanel {
                        entries.forEachIndexed { idx, item ->
                            if (idx > 0) HorizontalDivider(color = HudColors.BorderSubtle)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val f = File(item.path)
                                        if (item.isDirectory) {
                                            currentDir = f
                                        } else {
                                            editingFile = f
                                            editingText = CloneFileManager.readTextFile(item.path).getOrDefault("")
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (item.isDirectory) Icons.Default.Folder else Icons.Default.Code,
                                    null,
                                    tint = if (item.isDirectory) HudColors.Amber else HudColors.Cyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (item.isDirectory) "Folder" else "${item.sizeBytes} B", color = HudColors.TextSubtle, fontSize = 10.sp)
                                }
                                if (!item.isDirectory && rootDir != null) {
                                    val rel = item.path.removePrefix(rootDir.absolutePath).trimStart(File.separatorChar)
                                    IconButton(onClick = {
                                        onSyncFileToAllClones(File(item.path), rel, useExternal)
                                        statusBanner = "Synced ${item.name} to all clones"
                                    }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.CloudSync, "Sync All", tint = HudColors.Emerald, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = {
                                        onBulkDeleteFile(rel, useExternal, clones)
                                        refreshTick++
                                    }, modifier = Modifier.size(30.dp)) {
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

    editingFile?.let { f ->
        AlertDialog(
            onDismissRequest = { editingFile = null },
            title = { Text(f.name, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    colors = nexusTextFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(260.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val parent = f.parentFile
                    if (parent != null) CloneFileManager.writeTextFile(parent, f.name, editingText)
                    editingFile = null
                    refreshTick++
                    statusBanner = "Saved ${f.name}"
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingFile = null }) { Text("Cancel") } }
        )
    }

    if (showNewFileDialog) {
        var name by remember { mutableStateOf("script.lua") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("New Script / File", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Filename") }, singleLine = true, colors = nexusTextFieldColors(), shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Content") }, colors = nexusTextFieldColors(), shape = RoundedCornerShape(10.dp), modifier = Modifier.height(140.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val dir = currentDir
                    if (dir != null && name.isNotBlank()) {
                        CloneFileManager.writeTextFile(dir, name.trim(), body)
                        refreshTick++
                    }
                    showNewFileDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNewFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Folder", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Folder name") }, singleLine = true, colors = nexusTextFieldColors(), shape = RoundedCornerShape(10.dp))
            },
            confirmButton = {
                TextButton(onClick = {
                    val dir = currentDir
                    if (dir != null && name.isNotBlank()) {
                        File(dir, name.trim()).mkdirs()
                        refreshTick++
                    }
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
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
    val fmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.US) }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FishyPrimaryPillButton(
            text = "Create Full Snapshot (${clones.size} clones)",
            onClick = { onCreateBackup(clones) },
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
            if (backups.isEmpty()) {
                item {
                    NexusDashedSlotCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No backups yet — create a snapshot to preserve all clones, cookies, and scripts.", color = HudColors.TextMuted, fontSize = 12.sp)
                    }
                }
            } else {
                item {
                    NexusUnifiedPanel {
                        backups.forEachIndexed { idx, b ->
                            if (idx > 0) HorizontalDivider(color = HudColors.BorderSubtle)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val mb = String.format(Locale.US, "%.1f", b.sizeBytes / (1024.0 * 1024.0))
                                    Text(b.fileName, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$mb MB · ${fmt.format(Date(b.createdAtMs))}", color = HudColors.TextMuted, fontSize = 11.sp)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FishyGhostPillButton("Restore", onClick = { onRestoreBackup(b.filePath) })
                                    IconButton(onClick = { onDeleteBackup(b.filePath) }, modifier = Modifier.size(30.dp)) {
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
}
