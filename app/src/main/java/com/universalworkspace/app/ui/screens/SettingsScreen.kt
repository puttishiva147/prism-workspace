package com.universalworkspace.app.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.universalworkspace.app.AppDestination
import com.universalworkspace.app.WorkspaceUiState
import com.universalworkspace.app.WorkspaceViewModel
import com.universalworkspace.app.data.GestureMode
import com.universalworkspace.app.data.MemoryBudgetMode
import com.universalworkspace.app.data.ThemeMode
import com.universalworkspace.app.data.WorkspaceLayoutMode
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.ui.components.IsolationPill
import com.universalworkspace.app.ui.components.PrismLogoMark
import com.universalworkspace.app.ui.components.StgBrandBadge
import com.universalworkspace.app.ui.components.UnsupportedWebViewBanner
import com.universalworkspace.app.ui.theme.PrismTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val prefs = state.preferences
    var confirmingClearWindow by remember { mutableStateOf<WorkspaceWindow?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(modifier = Modifier.fillMaxWidth().background(palette.surface)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "PRISM / SYSTEM",
                        style = com.universalworkspace.app.ui.theme.PrismType.sectionKicker,
                        color = palette.accent
                    )
                    Text(
                        text = "ISOLATION ENGINE · LAYOUTS · MEMORY · PRIVACY",
                        style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                        color = palette.textSecondary
                    )
                }
                StgBrandBadge()
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.capabilities?.let { caps ->
                if (!caps.multiProfileSupported) {
                    item { UnsupportedWebViewBanner(versionName = caps.webViewVersionName) }
                }
            }

            // Isolation Engine & Diagnostics
            item {
                SettingsSection(title = "Session Isolation Engine") {
                    val caps = state.capabilities
                    InfoRow(
                        label = "System WebView",
                        value = if (caps != null) "${caps.webViewPackageName} (${caps.webViewVersionName})" else "Inspecting…"
                    )
                    InfoRow(
                        label = "Multi-Profile Support",
                        value = if (caps?.multiProfileSupported == true) "Active (Chromium ProfileStore)" else "Unavailable — update WebView",
                        valueColor = if (caps?.multiProfileSupported == true) palette.success else palette.warning
                    )
                    InfoRow(
                        label = "Per-Profile Data Wipe",
                        value = if (caps?.deleteBrowsingDataSupported == true) "Supported (WebStorageCompat)" else "Profile-scoped fallback"
                    )
                    InfoRow(
                        label = "Registered Profiles",
                        value = "${caps?.activeProfileCount ?: 0} on-device"
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { viewModel.runIsolationAudit() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Run Live Isolation Self-Test")
                    }

                    state.auditResult?.let { result ->
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = (if (result.passed) palette.success else palette.warning).copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                (if (result.passed) palette.success else palette.warning).copy(alpha = 0.4f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = result.summary,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (result.passed) palette.success else palette.warning
                                )
                                result.checks.forEach { check ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (check.passed) palette.success else palette.warning,
                                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                        )
                                        Column {
                                            Text(check.title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                            Text(check.detail, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Appearance
            item {
                SettingsSection(title = "Appearance") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.label.substringBefore(" ")) }
                            )
                        }
                    }
                    ToggleRow(
                        title = "Show Window Indicator Strip",
                        subtitle = "Keep the color-coded quick switcher and swipe bar visible.",
                        checked = prefs.showWindowIndicatorStrip,
                        onCheckedChange = { viewModel.setShowWindowIndicatorStrip(it) }
                    )
                    ToggleRow(
                        title = "Compact Window Bar",
                        subtitle = "Show window label and isolation tag in single-window mode.",
                        checked = prefs.compactPaneHeaders,
                        onCheckedChange = { viewModel.setCompactPaneHeaders(it) }
                    )
                }
            }

            // Workspace Layout & Gestures
            item {
                SettingsSection(title = "Layout & Swipe Navigation") {
                    Text("Default Startup Layout", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            WorkspaceLayoutMode.SINGLE,
                            WorkspaceLayoutMode.SPLIT_2_VERTICAL,
                            WorkspaceLayoutMode.SPLIT_3_TOP_WIDE,
                            WorkspaceLayoutMode.GRID_4
                        ).forEach { mode ->
                            FilterChip(
                                selected = prefs.defaultLayout == mode,
                                onClick = { viewModel.setDefaultLayout(mode) },
                                label = { Text(mode.shortLabel) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Horizontal Gesture Mode", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    GestureMode.entries.forEach { mode ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.setGestureMode(mode) },
                            color = if (prefs.gestureMode == mode) palette.accentSoft else palette.surfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (prefs.gestureMode == mode) palette.accent else palette.border
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(mode.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }

            // Session Restoration & Performance
            item {
                SettingsSection(title = "Restoration & Memory") {
                    state.poolMetrics?.let { m ->
                        Surface(
                            color = palette.surfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Memory, null, tint = palette.accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${m.liveCount} warm · ${m.visibleCount} active · ${m.sleepingCount} saved",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        "${m.availableRamMb} MB available of ${m.totalRamMb} MB device RAM",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                    ToggleRow(
                        title = "Open Home Shortcuts on Launch",
                        subtitle = "Show your saved AI account cards immediately on reopen for one-tap restoration. Closing the app never deletes accounts.",
                        checked = prefs.openHomeOnLaunch,
                        onCheckedChange = { viewModel.setOpenHomeOnLaunch(it) }
                    )
                    ToggleRow(
                        title = "Restore Windows on Launch",
                        subtitle = "Reopen your saved workspace layout and window order after restart.",
                        checked = prefs.restoreWindowsOnLaunch,
                        onCheckedChange = { viewModel.setRestoreWindows(it) }
                    )
                    ToggleRow(
                        title = "Preserve Navigation History",
                        subtitle = "Save compact WebView state snapshots when windows sleep or park to Home.",
                        checked = prefs.restoreNavigationState,
                        onCheckedChange = { viewModel.setRestoreNavigationState(it) }
                    )
                    ToggleRow(
                        title = "Auto-Sleep Under Memory Pressure",
                        subtitle = "Safely save and suspend hidden background windows on low RAM.",
                        checked = prefs.autoSleepOnLowMemory,
                        onCheckedChange = { viewModel.setAutoSleepOnLowMemory(it) }
                    )
                    Text("Warm Background Window Limit", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    MemoryBudgetMode.entries.forEach { mode ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.setMemoryBudgetMode(mode) },
                            color = if (prefs.memoryBudgetMode == mode) palette.accentSoft else palette.surfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (prefs.memoryBudgetMode == mode) palette.accent else palette.border
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(mode.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.sleepHiddenWindowsNow() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save & Sleep Hidden Windows Now")
                    }
                }
            }

            // Per-Account Surgical Data Clearing
            item {
                SettingsSection(title = "Individual Session Data (Clear Separately)") {
                    Text(
                        "Clearing an account only erases its isolated Chromium profile. Every other account stays logged in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    if (state.windows.isEmpty()) {
                        Text(
                            "No active windows yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textTertiary
                        )
                    } else {
                        state.windows.forEach { win ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surfaceElevated)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        win.displayLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(win.safeHost, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                                        IsolationPill(profileTag = win.shortProfileTag)
                                    }
                                }
                                TextButton(onClick = { confirmingClearWindow = win }) {
                                    Icon(Icons.Rounded.DeleteSweep, null, tint = palette.danger, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clear", color = palette.danger, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Security, Permissions & Downloads
            item {
                SettingsSection(title = "Privacy, Security & Downloads") {
                    ToggleRow(
                        title = "Safe Browsing Protection",
                        subtitle = "Enable Chromium phishing and malware URL checks.",
                        checked = prefs.safeBrowsingEnabled,
                        onCheckedChange = { viewModel.setSafeBrowsing(it) }
                    )
                    ToggleRow(
                        title = "Per-Profile Third-Party Cookies",
                        subtitle = "Required by many SSO/OAuth login flows. Still strictly isolated inside each window's profile.",
                        checked = prefs.thirdPartyCookiesPerProfile,
                        onCheckedChange = { viewModel.setThirdPartyCookiesPerProfile(it) }
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.navigateTo(AppDestination.DOWNLOADS) },
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = palette.accent)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Downloads Manager", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    "${state.downloads.size} recorded download(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, null, tint = palette.textTertiary)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = palette.surfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Security, null, tint = palette.success, modifier = Modifier.size(18.dp))
                            Text(
                                "Privacy Guarantee: Prism stores all cookies, profiles, and metadata strictly inside Android's private app sandbox (cloud backup disabled). Prism never collects conversation content, logs tokens, or transmits session data externally. Some providers restrict embedded WebView login (e.g., Google OAuth disallowed_useragent); Prism respects those policies and provides a standard browser fallback.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            // About & STG Branding
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.surfaceCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PrismLogoMark(size = 46.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Prism Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Version 2.2.0 · Multi-Account Workspace Edition",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            StgBrandBadge()
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    confirmingClearWindow?.let { win ->
        AlertDialog(
            onDismissRequest = { confirmingClearWindow = null },
            containerColor = palette.surfaceElevated,
            title = { Text("Clear Single Account Data?", color = palette.textPrimary) },
            text = {
                Text(
                    "This wipes cookies, cache, localStorage, and site data ONLY for \"${win.displayLabel}\" (profile ${win.shortProfileTag}). All other windows remain logged in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearSingleWindowData(win)
                        confirmingClearWindow = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) {
                    Text("Clear This Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingClearWindow = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DownloadsScreen(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val context = LocalContext.current
    val dateFmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.navigateTo(AppDestination.SETTINGS) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = palette.textPrimary)
            }
            Text(
                text = "Downloads",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (state.downloads.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearDownloadRecords() }) {
                    Text("Clear List", color = palette.danger)
                }
            }
        }

        if (state.downloads.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Download, null, tint = palette.textTertiary, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text("No downloads yet", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(
                    "Files downloaded from any isolated window are routed to Android's Downloads folder using that window's own session cookies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.downloads, key = { it.id }) { dl ->
                    Surface(
                        color = palette.surfaceCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = palette.accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dl.filename, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${dl.windowTitle} · ${dl.host}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sizeText = if (dl.contentLength > 0) Formatter.formatShortFileSize(context, dl.contentLength) else dl.status
                                Text(
                                    "$sizeText · ${dateFmt.format(Date(dl.createdAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textTertiary
                                )
                            }
                            IconButton(onClick = { viewModel.deleteDownloadRecord(dl.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove", tint = palette.textTertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = PrismTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.surface,
        shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(4.dp).background(palette.accent))
                Text(
                    text = title.uppercase(),
                    style = com.universalworkspace.app.ui.theme.PrismType.sectionKicker,
                    color = palette.textSecondary
                )
            }
            HorizontalDivider(color = palette.border)
            content()
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color? = null
) {
    val palette = PrismTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor ?: palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = PrismTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
