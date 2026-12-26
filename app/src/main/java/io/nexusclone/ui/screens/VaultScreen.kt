package io.nexusclone.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import io.nexusclone.vault.CookieSessionManager
import kotlinx.coroutines.launch

@Composable
fun VaultScreen(
    clones: List<CloneInstance>,
    cookies: List<CookieSessionEntry>,
    backups: List<BackupArchiveInfo>,
    onSaveCookie: (label: String, instanceKey: String, rawCookie: String, passphrase: String) -> Unit,
    onApplyCookie: (CookieSessionEntry, CloneInstance, String, Boolean) -> Unit,
    onDeleteCookie: (String) -> Unit,
    onCreateBackup: (List<CloneInstance>) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit
) {
    var tabIndex by remember { mutableStateOf(0) }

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
                "Multi-account Roblox cookies & clone backups",
                color = HudColors.TextMuted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tabIndex == 0) {
                    FishyPrimaryPillButton("Cookie Sessions", onClick = { tabIndex = 0 }, modifier = Modifier.weight(1f))
                    FishyGhostPillButton("Backup & Restore", onClick = { tabIndex = 1 }, modifier = Modifier.weight(1f))
                } else {
                    FishyGhostPillButton("Cookie Sessions", onClick = { tabIndex = 0 }, modifier = Modifier.weight(1f))
                    FishyPrimaryPillButton("Backup & Restore", onClick = { tabIndex = 1 }, modifier = Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(12.dp))

            if (tabIndex == 0) {
                CookieSessionsTab(
                    clones = clones,
                    cookies = cookies,
                    onSaveCookie = onSaveCookie,
                    onApplyCookie = onApplyCookie,
                    onDeleteCookie = onDeleteCookie
                )
            } else {
                BackupRestoreTab(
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
                                Text(
                                    "${inst.displayLabel} (Slot #${inst.userId + 1})",
                                    color = HudColors.HeadingInk,
                                    fontSize = 13.sp
                                )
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
                                        onFailure = { e ->
                                            verifyStatus = "Invalid: ${e.message}"
                                        }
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

    // Choose Which Clone to Login Dialog
    assigningEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { assigningEntry = null },
            containerColor = Color(0xFFF0F3F7),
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
