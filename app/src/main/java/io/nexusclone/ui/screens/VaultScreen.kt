package io.nexusclone.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.BackupArchiveInfo
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.CookieSessionEntry
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.vault.CloneFileItem
import io.nexusclone.vault.CloneFileManager
import io.nexusclone.vault.CookieSessionManager
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun VaultScreen(
    clones: List<CloneInstance>,
    initialCloneKey: String? = null,
    cookies: List<CookieSessionEntry>,
    backups: List<BackupArchiveInfo>,
    onImportFileToDir: (File, () -> Unit) -> Unit,
    onSyncFileToAllClones: (File, String, Boolean) -> Unit,
    onSaveCookie: (label: String, instanceKey: String, rawCookie: String, passphrase: String) -> Unit,
    onApplyCookie: (CookieSessionEntry, CloneInstance, String, Boolean) -> Unit,
    onDeleteCookie: (String) -> Unit,
    onCreateBackup: (List<CloneInstance>) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Files, 1 = Cookies, 2 = Backups

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                "Vault",
                color = HudColors.HeadingInk,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Clone files (Delta autoexec/configs), cookies & backups",
                color = HudColors.TextMuted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Files", "Cookies", "Backups").forEachIndexed { idx, title ->
                    if (tabIndex == idx) {
                        FishyPrimaryPillButton(title, onClick = { tabIndex = idx }, modifier = Modifier.weight(1f))
                    } else {
                        FishyGhostPillButton(title, onClick = { tabIndex = idx }, modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (tabIndex) {
                0 -> CloneFilesTab(
                    clones = clones,
                    initialCloneKey = initialCloneKey,
                    onImportFileToDir = onImportFileToDir,
                    onSyncFileToAllClones = onSyncFileToAllClones
                )
                1 -> CookieSessionsTab(
                    clones = clones,
                    cookies = cookies,
                    onSaveCookie = onSaveCookie,
                    onApplyCookie = onApplyCookie,
                    onDeleteCookie = onDeleteCookie
                )
                else -> BackupRestoreTab(
                    clones = clones,
                    backups = backups,
                    onCreateBackup = onCreateBackup,
                    onRestoreBackup = onRestoreBackup,
                    onDeleteBackup = onDeleteBackup
                )
            }
        }
    }
}

@Composable
private fun CloneFilesTab(
    clones: List<CloneInstance>,
    initialCloneKey: String? = null,
    onImportFileToDir: (File, () -> Unit) -> Unit,
    onSyncFileToAllClones: (File, String, Boolean) -> Unit
) {
    if (clones.isEmpty()) {
        HudCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("No clones available", color = HudColors.HeadingInk, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Clone Roblox on Dashboard first to browse its Delta autoexec, workspace, and config folders.", color = HudColors.TextMuted, fontSize = 12.sp)
            }
        }
        return
    }

    val startIdx = remember(clones, initialCloneKey) {
        clones.indexOfFirst { it.instanceKey == initialCloneKey }.takeIf { it >= 0 } ?: 0
    }
    var selectedCloneIdx by remember(startIdx) { mutableIntStateOf(startIdx) }
    val activeClone = clones[selectedCloneIdx.coerceIn(0, clones.lastIndex)]
    var useExternal by remember { mutableStateOf(true) }
    var currentDir by remember(activeClone.instanceKey, useExternal) {
        mutableStateOf(
            if (useExternal) CloneFileManager.getExternalRoot(activeClone.userId)
            else CloneFileManager.getInternalRoot(activeClone.packageName, activeClone.userId)
        )
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<CloneFileItem>>(emptyList()) }

    var editingFileName by remember { mutableStateOf<String?>(null) }
    var editingContent by remember { mutableStateOf("") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("script.lua") }

    val rootDir = remember(activeClone.instanceKey, useExternal) {
        if (useExternal) CloneFileManager.getExternalRoot(activeClone.userId)
        else CloneFileManager.getInternalRoot(activeClone.packageName, activeClone.userId)
    }

    LaunchedEffect(currentDir, refreshTick) {
        items = CloneFileManager.listFiles(currentDir)
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            // Clone slot selector pills
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                clones.forEachIndexed { idx, inst ->
                    FilterChip(
                        selected = idx == selectedCloneIdx,
                        onClick = { selectedCloneIdx = idx },
                        label = { Text(inst.displayLabel, fontSize = 11.sp) }
                    )
                }
            }
        }

        item {
            // Storage Root + Quick Shortcuts (External / Internal / Delta Autoexec / App Files)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = useExternal,
                    onClick = {
                        useExternal = true
                        currentDir = CloneFileManager.getExternalRoot(activeClone.userId)
                    },
                    label = { Text("External", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = !useExternal,
                    onClick = {
                        useExternal = false
                        currentDir = CloneFileManager.getInternalRoot(activeClone.packageName, activeClone.userId)
                    },
                    label = { Text("Internal", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        useExternal = true
                        currentDir = CloneFileManager.getDeltaAutoexecDir(activeClone.userId)
                    },
                    label = { Text("Delta Autoexec", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        useExternal = true
                        currentDir = CloneFileManager.getExternalAppFilesDir(activeClone.packageName, activeClone.userId)
                    },
                    label = { Text("Android/data", fontSize = 11.sp) }
                )
            }
        }

        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val rel = currentDir.absolutePath.removePrefix(rootDir.absolutePath).ifBlank { "/" }
                    Text("Path: $rel", color = HudColors.HeadingInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (currentDir.canonicalPath != rootDir.canonicalPath) {
                            IconButton(
                                onClick = {
                                    currentDir.parentFile?.let { p ->
                                        if (p.canonicalPath.startsWith(rootDir.canonicalPath)) currentDir = p
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Default.ArrowUpward, "Up", tint = HudColors.HeadingInk) }
                        }
                        IconButton(onClick = { showNewFileDialog = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.NoteAdd, "New Script/File", tint = HudColors.Cyan)
                        }
                        IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.CreateNewFolder, "New Folder", tint = HudColors.Violet)
                        }
                        IconButton(
                            onClick = { onImportFileToDir(currentDir) { refreshTick++ } },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, "Import from Phone", tint = HudColors.Emerald)
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Text("Folder is empty. Tap + File or Import to add scripts/configs.", color = HudColors.TextMuted, fontSize = 12.sp)
            }
        } else {
            items(items, key = { it.path }) { item ->
                HudCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (item.isDirectory) {
                                currentDir = File(item.path)
                            } else {
                                CloneFileManager.readTextFile(item.path).onSuccess { text ->
                                    editingFileName = item.name
                                    editingContent = text
                                }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                if (item.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                null,
                                tint = if (item.isDirectory) HudColors.Amber else HudColors.Cyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.padding(start = 10.dp)) {
                                Text(item.name, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (item.isDirectory) "Folder" else "${(item.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                    color = HudColors.TextSubtle,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        if (!item.isDirectory && clones.size > 1) {
                            IconButton(
                                onClick = {
                                    val relSub = File(item.path).absolutePath
                                        .removePrefix(rootDir.absolutePath)
                                        .trimStart(File.separatorChar)
                                    onSyncFileToAllClones(File(item.path), relSub, useExternal)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, "Sync to All Clones", tint = HudColors.Emerald, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(
                            onClick = {
                                CloneFileManager.deletePath(item.path)
                                refreshTick++
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Delete, "Delete", tint = HudColors.Crimson, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = HudColors.DialogBg,
            title = { Text("Create Folder", color = HudColors.HeadingInk) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name (e.g. Autoexecute)") },
                    singleLine = true
                )
            },
            confirmButton = {
                FishyPrimaryPillButton("Create", onClick = {
                    if (newFolderName.isNotBlank()) {
                        CloneFileManager.createFolder(currentDir, newFolderName)
                        newFolderName = ""
                        showNewFolderDialog = false
                        refreshTick++
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = HudColors.DialogBg,
            title = { Text("New Script / Config File", color = HudColors.HeadingInk) },
            text = {
                OutlinedTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    label = { Text("File name (e.g. autoexec.lua)") },
                    singleLine = true
                )
            },
            confirmButton = {
                FishyPrimaryPillButton("Open Editor", onClick = {
                    if (newFileName.isNotBlank()) {
                        editingFileName = newFileName.trim()
                        editingContent = ""
                        showNewFileDialog = false
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") } }
        )
    }

    editingFileName?.let { fname ->
        AlertDialog(
            onDismissRequest = { editingFileName = null },
            containerColor = HudColors.DialogBg,
            title = { Text("Edit $fname", color = HudColors.HeadingInk) },
            text = {
                OutlinedTextField(
                    value = editingContent,
                    onValueChange = { editingContent = it },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                FishyPrimaryPillButton("Save", onClick = {
                    CloneFileManager.writeTextFile(currentDir, fname, editingContent)
                    editingFileName = null
                    refreshTick++
                })
            },
            dismissButton = { TextButton(onClick = { editingFileName = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CookieSessionsTab(
    clones: List<CloneInstance>,
    cookies: List<CookieSessionEntry>,
    onSaveCookie: (String, String, String, String) -> Unit,
    onApplyCookie: (CookieSessionEntry, CloneInstance, String, Boolean) -> Unit,
    onDeleteCookie: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var label by remember { mutableStateOf("") }
    var rawCookie by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var verifyStatus by remember { mutableStateOf<String?>(null) }
    var selectedCloneKey by remember(clones) { mutableStateOf(clones.firstOrNull()?.instanceKey ?: "") }
    var assigningEntry by remember { mutableStateOf<CookieSessionEntry?>(null) }
    var dialogSelectedKey by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Roblox Account Cookie", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Account label (auto-filled on Verify)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rawCookie,
                        onValueChange = { rawCookie = it; verifyStatus = null },
                        label = { Text("Paste .ROBLOSECURITY cookie") },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Optional vault passphrase") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (clones.isNotEmpty()) {
                        Text("Default clone slot:", color = HudColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        clones.forEach { inst ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedCloneKey = inst.instanceKey }
                            ) {
                                RadioButton(
                                    selected = selectedCloneKey == inst.instanceKey,
                                    onClick = { selectedCloneKey = inst.instanceKey }
                                )
                                Text("${inst.displayLabel} (Slot #${inst.userId + 1})", color = HudColors.HeadingInk, fontSize = 13.sp)
                            }
                        }
                    }

                    if (verifyStatus != null) {
                        HudStatusPill(
                            text = verifyStatus!!,
                            color = if (verifyStatus!!.startsWith("Verified")) HudColors.Emerald else HudColors.Crimson
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FishyGhostPillButton(
                            text = "Verify",
                            onClick = {
                                scope.launch {
                                    verifyStatus = "Checking Roblox API..."
                                    val res = CookieSessionManager.verifyRobloxCookie(rawCookie)
                                    res.fold(
                                        onSuccess = { u ->
                                            if (label.isBlank()) label = u.username
                                            verifyStatus = "Verified: ${u.username} (ID ${u.userId})"
                                        },
                                        onFailure = { e -> verifyStatus = "Invalid: ${e.message}" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FishyPrimaryPillButton(
                            text = "Save Cookie",
                            onClick = {
                                if (rawCookie.isNotBlank()) {
                                    onSaveCookie(label, selectedCloneKey.ifBlank { "unassigned" }, rawCookie, passphrase)
                                    label = ""
                                    rawCookie = ""
                                    verifyStatus = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            Text("Saved Accounts (${cookies.size})", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        items(cookies, key = { it.id }) { c ->
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.accountLabel, color = HudColors.HeadingInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(c.cookiePreview, color = HudColors.TextSubtle, fontSize = 11.sp)
                    }
                    if (clones.isNotEmpty()) {
                        FishyPrimaryPillButton(
                            text = "Login Clone",
                            onClick = {
                                dialogSelectedKey = clones.find { it.instanceKey == c.instanceKey }?.instanceKey
                                    ?: clones.first().instanceKey
                                assigningEntry = c
                            }
                        )
                    }
                    IconButton(onClick = { onDeleteCookie(c.id) }) {
                        Icon(Icons.Default.Delete, "Delete", tint = HudColors.Crimson)
                    }
                }
            }
        }
    }

    assigningEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { assigningEntry = null },
            containerColor = HudColors.DialogBg,
            title = { Text("Login '${entry.accountLabel}'", color = HudColors.HeadingInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pick which clone slot should auto-sign in with this cookie:", color = HudColors.TextMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    clones.forEach { inst ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dialogSelectedKey = inst.instanceKey }
                        ) {
                            RadioButton(
                                selected = dialogSelectedKey == inst.instanceKey,
                                onClick = { dialogSelectedKey = inst.instanceKey }
                            )
                            Text("${inst.displayLabel} (Slot #${inst.userId + 1})", color = HudColors.HeadingInk, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                FishyPrimaryPillButton(
                    text = "Apply & Launch",
                    onClick = {
                        val chosen = clones.find { it.instanceKey == dialogSelectedKey } ?: clones.first()
                        assigningEntry = null
                        onApplyCookie(entry, chosen, passphrase, true)
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    val chosen = clones.find { it.instanceKey == dialogSelectedKey } ?: clones.first()
                    assigningEntry = null
                    onApplyCookie(entry, chosen, passphrase, false)
                }) { Text("Stage Only") }
            }
        )
    }
}

@Composable
private fun BackupRestoreTab(
    clones: List<CloneInstance>,
    backups: List<BackupArchiveInfo>,
    onCreateBackup: (List<CloneInstance>) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit
) {
    var selectedKeys by remember(clones) { mutableStateOf(clones.map { it.instanceKey }.toSet()) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Export Selected Clones", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    if (clones.isEmpty()) {
                        Text("No clones installed to back up.", color = HudColors.TextMuted, fontSize = 13.sp)
                    } else {
                        clones.forEach { inst ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = inst.instanceKey in selectedKeys,
                                    onCheckedChange = { checked ->
                                        selectedKeys = if (checked) selectedKeys + inst.instanceKey else selectedKeys - inst.instanceKey
                                    }
                                )
                                Text(inst.displayLabel, color = HudColors.HeadingInk, fontSize = 13.sp)
                            }
                        }
                        FishyPrimaryPillButton(
                            text = "Export Backup (.zip)",
                            onClick = {
                                val chosen = clones.filter { it.instanceKey in selectedKeys }
                                if (chosen.isNotEmpty()) onCreateBackup(chosen)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Text("Saved Backups (${backups.size})", color = HudColors.HeadingInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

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
                        Text(b.fileName, color = HudColors.HeadingInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("${b.sizeBytes / 1024} KB", color = HudColors.TextSubtle, fontSize = 11.sp)
                    }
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
