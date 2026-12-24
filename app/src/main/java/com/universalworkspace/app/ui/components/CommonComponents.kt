package com.universalworkspace.app.ui.components

import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.universalworkspace.app.data.AppCategory
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.PlatformSpec
import com.universalworkspace.app.data.UserAgentMode
import com.universalworkspace.app.data.WindowRuntimeStatus
import com.universalworkspace.app.data.WorkspaceLayoutMode
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.session.ProfileManager
import com.universalworkspace.app.ui.theme.PrismTheme
import com.universalworkspace.app.webview.WebPopupRequest
import com.universalworkspace.app.webview.configureIsolatedWebViewSettings

@Composable
fun PlatformBadge(
    monogram: String,
    accentColorHex: Long,
    size: Dp = 36.dp,
    cornerRadius: Dp = com.universalworkspace.app.ui.theme.PrismRadius.control,
    platformId: String = "",
    isActive: Boolean = false
) {
    PlatformLogo(
        platformId = platformId,
        monogram = monogram,
        accentColorHex = accentColorHex,
        size = size,
        cornerRadius = cornerRadius,
        isActive = isActive
    )
}

@Composable
fun StatusDot(
    status: WindowRuntimeStatus,
    size: Dp = 5.dp
) {
    val palette = PrismTheme.palette
    val color = when (status) {
        WindowRuntimeStatus.VISIBLE -> palette.success
        WindowRuntimeStatus.LIVE -> palette.accent
        WindowRuntimeStatus.SLEEPING -> palette.textTertiary
        WindowRuntimeStatus.ERROR -> palette.danger
        WindowRuntimeStatus.IDLE -> palette.borderStrong
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(1.dp))
            .background(color)
    )
}

@Composable
fun IsolationPill(
    profileTag: String,
    modifier: Modifier = Modifier,
    isIsolated: Boolean = true
) {
    val palette = PrismTheme.palette
    val tint = if (isIsolated) palette.success else palette.warning
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro))
            .background(palette.surface)
            .border(0.75.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = if (isIsolated) Icons.Rounded.Lock else Icons.Rounded.Warning,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(9.dp)
        )
        Text(
            text = if (isIsolated) profileTag.uppercase() else "SHARED",
            color = tint,
            style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
            maxLines = 1
        )
    }
}

@Composable
fun UnsupportedWebViewBanner(
    versionName: String,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.warning.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = palette.warning,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Update Android System WebView for Account Isolation",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
                Text(
                    text = "Installed WebView ($versionName) does not report MULTI_PROFILE support. Separate accounts cannot be safely isolated until System WebView is updated from Google Play.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutPickerSheet(
    currentLayout: WorkspaceLayoutMode,
    windowCount: Int,
    onSelect: (WorkspaceLayoutMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = com.universalworkspace.app.ui.theme.PrismRadius.sheet, topEnd = com.universalworkspace.app.ui.theme.PrismRadius.sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "PRISM / LAYOUT MODE",
                style = com.universalworkspace.app.ui.theme.PrismType.sectionKicker,
                color = palette.accent
            )
            Text(
                text = "Configure Workspace Geometry",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            Text(
                text = "Switch between focus, floating freeform, or simultaneous split panes without reloading active sessions.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            WorkspaceLayoutMode.entries.forEach { mode ->
                val selected = mode == currentLayout
                val needsMoreWindows = windowCount < mode.paneCount
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel))
                        .clickable {
                            onSelect(mode)
                            onDismiss()
                        },
                    color = if (selected) palette.accentSoft else palette.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) palette.accent else palette.border
                    ),
                    shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LayoutPreviewGlyph(
                            mode = mode,
                            tint = if (selected) palette.accent else palette.textSecondary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (needsMoreWindows) {
                                    "${mode.paneCount} panes · add ${mode.paneCount - windowCount} more window(s) to fill"
                                } else {
                                    "${mode.paneCount} simultaneous interactive window(s)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = palette.accent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutPreviewGlyph(
    mode: WorkspaceLayoutMode,
    tint: Color
) {
    val boxMod = Modifier
        .size(width = 40.dp, height = 30.dp)
        .clip(RoundedCornerShape(6.dp))
        .border(1.dp, tint.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
        .padding(3.dp)
    val cellBg = tint.copy(alpha = 0.28f)
    val cellShape = RoundedCornerShape(3.dp)

    when (mode) {
        WorkspaceLayoutMode.SINGLE -> Box(boxMod) {
            Box(Modifier.fillMaxSize().background(cellBg, cellShape))
        }
        WorkspaceLayoutMode.FREEFORM -> Box(boxMod) {
            Box(
                Modifier
                    .size(width = 20.dp, height = 14.dp)
                    .align(Alignment.TopStart)
                    .background(cellBg, cellShape)
                    .border(0.7.dp, tint, cellShape)
            )
            Box(
                Modifier
                    .size(width = 20.dp, height = 14.dp)
                    .align(Alignment.BottomEnd)
                    .background(tint.copy(alpha = 0.55f), cellShape)
                    .border(0.7.dp, tint, cellShape)
            )
        }
        WorkspaceLayoutMode.SPLIT_2_VERTICAL -> Column(boxMod, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth().background(cellBg, cellShape))
            Box(Modifier.weight(1f).fillMaxWidth().background(cellBg, cellShape))
        }
        WorkspaceLayoutMode.SPLIT_2_HORIZONTAL -> Row(boxMod, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
            Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
        }
        WorkspaceLayoutMode.SPLIT_3_TOP_WIDE -> Column(boxMod, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth().background(cellBg, cellShape))
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
                Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
            }
        }
        WorkspaceLayoutMode.SPLIT_3_LEFT_WIDE -> Row(boxMod, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth().background(cellBg, cellShape))
                Box(Modifier.weight(1f).fillMaxWidth().background(cellBg, cellShape))
            }
        }
        WorkspaceLayoutMode.SPLIT_3_STACK -> Column(boxMod, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(3) {
                Box(Modifier.weight(1f).fillMaxWidth().background(cellBg, cellShape))
            }
        }
        WorkspaceLayoutMode.GRID_4 -> Column(boxMod, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
                Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
                Box(Modifier.weight(1f).fillMaxHeight().background(cellBg, cellShape))
            }
        }
    }
}

@Composable
fun CreateWindowDialog(
    platform: PlatformSpec,
    suggestedAccountNumber: Int,
    onCreate: (accountLabel: String, customTitle: String, uaMode: UserAgentMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    var accountLabel by remember { mutableStateOf("Account $suggestedAccountNumber") }
    var customTitle by remember { mutableStateOf(platform.name) }
    var selectedUa by remember { mutableStateOf(UserAgentMode.DEFAULT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlatformBadge(platform.monogram, platform.accentColorHex, size = 38.dp, cornerRadius = 11.dp, platformId = platform.id)
                Column {
                    Text(
                        text = "New Isolated Window",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = platform.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Window Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accountLabel,
                    onValueChange = { accountLabel = it },
                    label = { Text("Account Label") },
                    placeholder = { Text("e.g. Work, Personal, Client A") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Display Mode",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(UserAgentMode.DEFAULT, UserAgentMode.DESKTOP).forEach { mode ->
                        FilterChip(
                            selected = selectedUa == mode,
                            onClick = { selectedUa = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                Text(
                    text = "Creates a brand-new Chromium profile with separate cookies, storage, and login session. ${platform.compatibilityNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(accountLabel, customTitle, selectedUa)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text("Launch Window")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RenameWindowDialog(
    window: WorkspaceWindow,
    onRename: (title: String, accountLabel: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    var title by remember { mutableStateOf(window.title) }
    var accountLabel by remember { mutableStateOf(window.accountLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = { Text("Rename Window", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accountLabel,
                    onValueChange = { accountLabel = it },
                    label = { Text("Account Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onRename(title, accountLabel)
                    onDismiss()
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CloseWindowDialog(
    window: WorkspaceWindow,
    onParkToHome: () -> Unit,
    onDeletePermanently: (wipeSessionData: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    var showPermanentConfirm by remember { mutableStateOf(false) }
    var wipe by remember { mutableStateOf(true) }

    if (!showPermanentConfirm) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = palette.surfaceElevated,
            title = { Text("Close Window?", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Saving \"${window.shortcutDisplayName}\" to Home hides it from the active stage while keeping your login session, cookies, and shortcut completely intact.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    TextButton(
                        onClick = { showPermanentConfirm = true },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Text(
                            text = "Remove account permanently…",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.danger
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onParkToHome()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Save to Home (Keep Login)", color = palette.onAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = palette.surfaceElevated,
            title = { Text("Remove Account Permanently?", color = palette.danger) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Permanently remove \"${window.shortcutDisplayName}\" from Prism and Home Shortcuts. All other accounts remain logged in and untouched.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { wipe = !wipe }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = wipe, onCheckedChange = { wipe = it })
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Also erase this account's cookies & isolated session data",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePermanently(wipe)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) {
                    Text(if (wipe) "Remove & Wipe" else "Remove Shortcut")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermanentConfirm = false }) { Text("Back") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomAppDialog(
    onSave: (name: String, url: String, category: AppCategory, accentColorHex: Long, launchNow: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AppCategory.CUSTOM) }
    var colorHex by remember { mutableLongStateOf(PlatformCatalog.customColorPalette.first()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = { Text("Add Custom Web App", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("App Name") },
                    placeholder = { Text("e.g. Notion, Internal Portal, Docs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL (HTTPS)") },
                    placeholder = { Text("https://app.example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = category.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        AppCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.label) },
                                onClick = {
                                    category = cat
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                Text(
                    text = "Accent Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlatformCatalog.customColorPalette) { hex ->
                        val selected = hex == colorHex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        onSave(name, url, category, colorHex, false)
                        onDismiss()
                    }
                ) {
                    Text("Save")
                }
                Button(
                    onClick = {
                        onSave(name, url, category, colorHex, true)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Save & Open")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Hosts a child WebView popup (`window.open` / `target="_blank"`) bound to the EXACT SAME
 * isolated Chromium profile as its opener window so same-account auth flows stay strictly
 * inside that account's partition and can communicate via `window.opener`.
 */
@Composable
fun PopupWebViewDialog(
    request: WebPopupRequest,
    profileManager: ProfileManager,
    darkModePreferred: Boolean,
    allowThirdPartyCookies: Boolean,
    safeBrowsingEnabled: Boolean,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    val context = LocalContext.current
    val childWebView = remember(request) {
        WebView(context).apply {
            profileManager.bindProfileToNewWebView(this, request.profileName)
            configureIsolatedWebViewSettings(
                webView = this,
                profileManager = profileManager,
                profileName = request.profileName,
                userAgentMode = UserAgentMode.DEFAULT,
                allowThirdPartyCookies = allowThirdPartyCookies,
                safeBrowsingEnabled = safeBrowsingEnabled,
                darkModePreferred = darkModePreferred,
                customZoomPercent = 100
            )
            webViewClient = object : WebViewClient() {}
            webChromeClient = object : WebChromeClient() {
                override fun onCloseWindow(window: WebView?) {
                    onDismiss()
                }
            }
            val transport = request.resultMsg.obj as? WebView.WebViewTransport
            transport?.webView = this
            request.resultMsg.sendToTarget()
        }
    }

    DisposableEffect(childWebView) {
        onDispose {
            runCatching {
                (childWebView.parent as? ViewGroup)?.removeView(childWebView)
                childWebView.stopLoading()
                childWebView.destroy()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IsolationPill(
                            profileTag = request.profileName.takeLast(6).uppercase(),
                            isIsolated = profileManager.isMultiProfileSupported
                        )
                        Text(
                            text = "Pop-up Window",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close popup", tint = palette.textPrimary)
                    }
                }
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { childWebView }
                )
            }
        }
    }
}
