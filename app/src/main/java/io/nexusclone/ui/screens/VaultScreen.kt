package io.nexusclone.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nexusclone.data.BackupArchiveInfo
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.CookieSessionEntry
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors

@Composable
fun VaultScreen(
    clones: List<CloneInstance>,
    cookies: List<CookieSessionEntry>,
    backups: List<BackupArchiveInfo>,
    onSaveCookie: (label: String, instanceKey: String, rawCookie: String, passphrase: String) -> Unit,
    onApplyCookie: (CookieSessionEntry, CloneInstance, String) -> Unit,
    onDeleteCookie: (String) -> Unit,
    onCreateBackup: (List<CloneInstance>) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit
) {
    var tabIndex by remember { mutableStateOf(0) } // 0 = Cookies, 1 = Backups

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HudColors.BgDeep)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            "VAULT · COOKIES & BACKUPS",
            color = HudColors.Cyan,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace
        )
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { tabIndex = 0 },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (tabIndex == 0) HudColors.Cyan else HudColors.SurfaceElevated,
                    contentColor = if (tabIndex == 0) Color(0xFF04121A) else HudColors.TextPrimary
                ),
                shape = RoundedCornerShape(8.dp)
            ) { Text("COOKIE SESSIONS", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            Button(
                onClick = { tabIndex = 1 },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (tabIndex == 1) HudColors.Violet else HudColors.SurfaceElevated,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) { Text("BACKUP & RESTORE", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }

        Spacer(Modifier.height(10.dp))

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

@Composable
private fun CookieSessionsTab(
    clones: List<CloneInstance>,
    cookies: List<CookieSessionEntry>,
    onSaveCookie: (String, String, String, String) -> Unit,
    onApplyCookie: (CookieSessionEntry, CloneInstance, String) -> Unit,
    onDeleteCookie: (String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var rawCookie by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    val defaultTarget = clones.firstOrNull()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth(), accentColor = HudColors.Cyan) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SAVE ENCRYPTED COOKIE SESSION", color = HudColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Account label (e.g. Alt #1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rawCookie,
                        onValueChange = { rawCookie = it },
                        label = { Text(".ROBLOSECURITY cookie value") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Optional encryption passphrase") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (rawCookie.isNotBlank()) {
                                onSaveCookie(label, defaultTarget?.instanceKey ?: "unassigned", rawCookie, passphrase)
                                label = ""
                                rawCookie = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = HudColors.Cyan, contentColor = Color(0xFF04121A))
                    ) { Text("ENCRYPT & SAVE SESSION", fontWeight = FontWeight.Bold) }
                }
            }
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
                        Text(c.accountLabel, color = HudColors.TextPrimary, fontWeight = FontWeight.Bold)
                        Text(c.cookiePreview, color = HudColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    if (defaultTarget != null) {
                        OutlinedButton(
                            onClick = { onApplyCookie(c, defaultTarget, passphrase) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("APPLY", fontSize = 11.sp) }
                    }
                    IconButton(onClick = { onDeleteCookie(c.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = HudColors.Crimson)
                    }
                }
            }
        }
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
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            HudCard(modifier = Modifier.fillMaxWidth(), accentColor = HudColors.Violet) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("EXPORT SELECTED CLONES", color = HudColors.Violet, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    if (clones.isEmpty()) {
                        Text("No clones installed to back up.", color = HudColors.TextMuted, fontSize = 12.sp)
                    } else {
                        clones.forEach { inst ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = inst.instanceKey in selectedKeys,
                                    onCheckedChange = { checked ->
                                        selectedKeys = if (checked) selectedKeys + inst.instanceKey else selectedKeys - inst.instanceKey
                                    }
                                )
                                Text(inst.displayLabel, color = HudColors.TextPrimary, fontSize = 13.sp)
                            }
                        }
                        Button(
                            onClick = {
                                val chosen = clones.filter { it.instanceKey in selectedKeys }
                                if (chosen.isNotEmpty()) onCreateBackup(chosen)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = HudColors.Violet)
                        ) { Text("EXPORT BACKUP ARCHIVE (.ZIP)", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        item {
            Text("SAVED BACKUP ARCHIVES (${backups.size})", color = HudColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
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
                        Text(b.fileName, color = HudColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("${b.sizeBytes / 1024} KB", color = HudColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    IconButton(onClick = { onRestoreBackup(b.filePath) }) {
                        Icon(Icons.Default.Restore, contentDescription = "Restore", tint = HudColors.Emerald)
                    }
                    IconButton(onClick = { onDeleteBackup(b.filePath) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = HudColors.Crimson)
                    }
                }
            }
        }
    }
}
