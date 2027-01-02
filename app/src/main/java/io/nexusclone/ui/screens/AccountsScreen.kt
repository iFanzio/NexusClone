package io.nexusclone.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.nexusclone.data.AccountHealthStatus
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.CookieSessionEntry
import io.nexusclone.ui.theme.AxiomPillChip
import io.nexusclone.ui.theme.FishyBackground
import io.nexusclone.ui.theme.FishyGhostPillButton
import io.nexusclone.ui.theme.FishyPrimaryPillButton
import io.nexusclone.ui.theme.HudCard
import io.nexusclone.ui.theme.HudColors
import io.nexusclone.ui.theme.HudStatusPill
import io.nexusclone.ui.theme.NexusCheckbox
import io.nexusclone.ui.theme.NexusDashedSlotCard
import io.nexusclone.ui.theme.NexusLoadingButton
import io.nexusclone.ui.theme.NexusUnifiedPanel
import io.nexusclone.ui.theme.nexusTextFieldColors
import io.nexusclone.vault.CookieSessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AccountsScreen(
    clones: List<CloneInstance>,
    cookies: List<CookieSessionEntry>,
    onRefreshCookies: () -> Unit,
    onApplyCookie: (CookieSessionEntry, CloneInstance, Boolean) -> Unit,
    onDeleteCookies: (Set<String>) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showBulkPasteDialog by remember { mutableStateOf(false) }
    var showBrowserLoginDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var clonePickerForCookie by remember { mutableStateOf<CookieSessionEntry?>(null) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var checkingAll by remember { mutableStateOf(false) }
    var checkProgress by remember { mutableIntStateOf(0) }

    FishyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (cookies.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${cookies.size} saved account(s)", color = HudColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FishyGhostPillButton(
                            text = if (selectMode) "Done" else "Select",
                            onClick = {
                                selectMode = !selectMode
                                if (!selectMode) selectedIds = emptySet()
                            }
                        )
                        if (selectMode && selectedIds.isNotEmpty()) {
                            FishyGhostPillButton(
                                text = "Delete (${selectedIds.size})",
                                onClick = {
                                    onDeleteCookies(selectedIds)
                                    selectedIds = emptySet()
                                    selectMode = false
                                },
                                textColor = HudColors.Crimson
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // Primary Action Row: Browser Login | Paste Cookies (Single/Bulk)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FishyPrimaryPillButton(
                    text = "Browser Login",
                    onClick = { showBrowserLoginDialog = true },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.Language, null, tint = HudColors.OnPrimary, modifier = Modifier.size(15.dp)) }
                )
                FishyGhostPillButton(
                    text = "Paste Cookies",
                    onClick = { showBulkPasteDialog = true },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.ContentPaste, null, tint = HudColors.tokens.ghostText, modifier = Modifier.size(15.dp)) }
                )
            }

            Spacer(Modifier.height(8.dp))

            // Secondary Row: Check All Health | Export Cookies
            if (cookies.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NexusLoadingButton(
                        text = "Check All Status",
                        loadingText = "Checking $checkProgress/${cookies.size}...",
                        isLoading = checkingAll,
                        onClick = {
                            if (!checkingAll) {
                                scope.launch {
                                    checkingAll = true
                                    checkProgress = 0
                                    for (c in cookies) {
                                        CookieSessionManager.refreshAccountHealth(context, c)
                                        checkProgress++
                                        onRefreshCookies()
                                        delay(350L)
                                    }
                                    checkingAll = false
                                    onToast("Checked ${cookies.size} account(s)")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Default.VerifiedUser, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                    )
                    FishyGhostPillButton(
                        text = "Export",
                        onClick = { showExportDialog = true },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = HudColors.tokens.ghostText, modifier = Modifier.size(14.dp)) }
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                if (cookies.isEmpty()) {
                    item {
                        HudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No Roblox accounts saved", color = HudColors.HeadingInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Use Browser Login (recommended to avoid security locks) or Paste Cookies in single/bulk format.",
                                    color = HudColors.TextMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                } else {
                    items(cookies, key = { it.id }) { entry ->
                        val isSelected = entry.id in selectedIds
                        val badgeColor = when (entry.healthStatus) {
                            AccountHealthStatus.ACTIVE -> HudColors.Emerald
                            AccountHealthStatus.WARNED -> HudColors.Amber
                            AccountHealthStatus.LOCKED, AccountHealthStatus.BANNED, AccountHealthStatus.SIGNED_OUT -> HudColors.Crimson
                            AccountHealthStatus.UNKNOWN -> HudColors.TextSubtle
                        }
                        HudCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (selectMode) {
                                        selectedIds = if (isSelected) selectedIds - entry.id else selectedIds + entry.id
                                    } else {
                                        clonePickerForCookie = entry
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectMode) {
                                    NexusCheckbox(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            selectedIds = if (it) selectedIds + entry.id else selectedIds - entry.id
                                        }
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            entry.accountLabel,
                                            color = HudColors.HeadingInk,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        HudStatusPill(entry.healthStatus.label, badgeColor)
                                    }
                                    Text(
                                        entry.statusNote.ifBlank { entry.cookiePreview },
                                        color = HudColors.TextMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!selectMode) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val updated = CookieSessionManager.refreshAccountHealth(context, entry)
                                                onRefreshCookies()
                                                onToast("${updated.accountLabel}: ${updated.healthStatus.label}")
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, "Check status", tint = HudColors.TextMuted, modifier = Modifier.size(17.dp))
                                    }
                                    FishyPrimaryPillButton(
                                        text = "Sign In",
                                        onClick = { clonePickerForCookie = entry },
                                        leadingIcon = { Icon(Icons.Default.Login, null, tint = Color.White, modifier = Modifier.size(13.dp)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Bulk / Single Paste Cookies Dialog
    if (showBulkPasteDialog) {
        BulkPasteCookiesDialog(
            onDismiss = { showBulkPasteDialog = false },
            onImported = { count ->
                showBulkPasteDialog = false
                onRefreshCookies()
                onToast("Imported $count account(s) & cleared clipboard")
            }
        )
    }

    // In-App Roblox Browser Login Dialog
    if (showBrowserLoginDialog) {
        RobloxBrowserLoginDialog(
            onDismiss = { showBrowserLoginDialog = false },
            onCapturedCookie = { rawCookie ->
                showBrowserLoginDialog = false
                scope.launch {
                    val res = CookieSessionManager.verifyRobloxCookie(rawCookie)
                    res.fold(
                        onSuccess = { u ->
                            CookieSessionManager.saveCookieSession(
                                context = context,
                                accountLabel = u.username,
                                instanceKey = "",
                                rawCookie = rawCookie,
                                robloxUserId = u.userId,
                                healthStatus = u.healthStatus,
                                statusNote = u.statusNote
                            )
                            onRefreshCookies()
                            onToast("Signed in & saved @${u.username}!")
                        },
                        onFailure = {
                            CookieSessionManager.saveCookieSession(context, "Roblox Account", "", rawCookie)
                            onRefreshCookies()
                            onToast("Saved cookie from browser login")
                        }
                    )
                }
            }
        )
    }

    // Export Cookies Dialog
    if (showExportDialog) {
        var fmt by remember { mutableStateOf(CookieSessionManager.CookieExportFormat.USER_COOKIE) }
        val targetList = if (selectedIds.isNotEmpty()) cookies.filter { it.id in selectedIds } else cookies
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export ${targetList.size} Cookie(s)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Clipboard auto-clears after 60 seconds for safety.", fontSize = 12.sp, color = HudColors.TextMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CookieSessionManager.CookieExportFormat.entries.forEach { f ->
                            FilterChip(
                                selected = fmt == f,
                                onClick = { fmt = f },
                                label = { Text(f.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val exported = CookieSessionManager.exportCookies(targetList, fmt)
                    clipboard.setText(AnnotatedString(exported))
                    showExportDialog = false
                    onToast("Copied ${targetList.size} cookie(s) — clears in 60s")
                    scope.launch {
                        delay(60_000L)
                        clipboard.setText(AnnotatedString(""))
                    }
                }) { Text("Copy") }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Clone Picker Dialog for applying an account to a specific clone
    clonePickerForCookie?.let { entry ->
        val robloxClones = clones.filter { it.isRobloxVariant }.ifEmpty { clones }
        AlertDialog(
            onDismissRequest = { clonePickerForCookie = null },
            title = { Text("Sign '${entry.accountLabel}' into Clone", fontWeight = FontWeight.Bold) },
            text = {
                if (robloxClones.isEmpty()) {
                    Text("No clones installed yet. Add a Roblox clone in Library first.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(robloxClones, key = { it.instanceKey }) { inst ->
                            HudCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(inst.displayLabel, color = HudColors.HeadingInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FishyGhostPillButton("Stage", onClick = {
                                            clonePickerForCookie = null
                                            onApplyCookie(entry, inst, false)
                                        })
                                        FishyPrimaryPillButton("Launch", onClick = {
                                            clonePickerForCookie = null
                                            onApplyCookie(entry, inst, true)
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { clonePickerForCookie = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun BulkPasteCookiesDialog(
    onDismiss: () -> Unit,
    onImported: (Int) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var rawInput by remember { mutableStateOf("") }
    var isImporting by remember { mutableStateOf(false) }
    var progressDone by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }

    val parsed = remember(rawInput) { CookieSessionManager.parseBulkCookies(rawInput) }

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        title = { Text("Paste Cookies (Single or Bulk)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Supports any layout: single cookie, one per line, user:cookie, user:pass:cookie, or JSON. Note: PC cookies are more likely to get locked than Browser Login.",
                    fontSize = 11.sp,
                    color = HudColors.TextMuted
                )
                OutlinedTextField(
                    value = rawInput,
                    onValueChange = { rawInput = it },
                    placeholder = { Text("Paste 1 or 50+ cookies here...") },
                    colors = nexusTextFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (parsed.isEmpty()) "0 valid cookies detected" else "${parsed.size} unique cookie(s) detected",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (parsed.isEmpty()) HudColors.TextSubtle else HudColors.Emerald
                    )
                    TextButton(onClick = {
                        rawInput = clipboard.getText()?.text.orEmpty()
                    }) { Text("Paste Clipboard") }
                }
                if (isImporting && progressTotal > 0) {
                    LinearProgressIndicator(
                        progress = { progressDone.toFloat() / progressTotal.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Verifying $progressDone / $progressTotal...", fontSize = 11.sp, color = HudColors.TextMuted)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsed.isNotEmpty() && !isImporting,
                onClick = {
                    scope.launch {
                        isImporting = true
                        progressTotal = parsed.size
                        progressDone = 0
                        var saved = 0
                        for (item in parsed) {
                            val verified = CookieSessionManager.verifyRobloxCookie(item.rawCookie).getOrNull()
                            CookieSessionManager.saveCookieSession(
                                context = context,
                                accountLabel = verified?.username?.takeIf { it.isNotBlank() && it != "Moderated Account" }
                                    ?: item.hintLabel.ifBlank { "Roblox #${saved + 1}" },
                                instanceKey = "",
                                rawCookie = item.rawCookie,
                                robloxUserId = verified?.userId ?: 0L,
                                healthStatus = verified?.healthStatus ?: AccountHealthStatus.SIGNED_OUT,
                                statusNote = verified?.statusNote ?: "Could not verify"
                            )
                            saved++
                            progressDone++
                        }
                        clipboard.setText(AnnotatedString(""))
                        isImporting = false
                        onImported(saved)
                    }
                }
            ) { Text("Verify & Add (${parsed.size})") }
        },
        dismissButton = {
            TextButton(enabled = !isImporting, onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RobloxBrowserLoginDialog(
    onDismiss: () -> Unit,
    onCapturedCookie: (String) -> Unit
) {
    var captured by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Roblox Browser Login", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Sign in below. NexusClone automatically captures your session cookie on this device (safer against locks).",
                    fontSize = 11.sp,
                    color = HudColors.TextMuted
                )
                AndroidView(
                    factory = { ctx ->
                        val cm = CookieManager.getInstance()
                        cm.removeAllCookies(null)
                        cm.flush()
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (captured) return
                                    val cookies = cm.getCookie("https://www.roblox.com").orEmpty()
                                    val match = cookies.split(";")
                                        .map { it.trim() }
                                        .firstOrNull { it.startsWith(".ROBLOSECURITY=") }
                                        ?.removePrefix(".ROBLOSECURITY=")
                                        ?.trim()
                                    if (!match.isNullOrBlank() && match.length >= 80) {
                                        captured = true
                                        onCapturedCookie(match)
                                    }
                                }
                            }
                            loadUrl("https://www.roblox.com/login")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
