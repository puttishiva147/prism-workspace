package com.universalworkspace.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.universalworkspace.app.data.AppCategory
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.PlatformSpec
import com.universalworkspace.app.data.WindowRuntimeStatus
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.ui.components.CloseWindowDialog
import com.universalworkspace.app.ui.components.CreateWindowDialog
import com.universalworkspace.app.ui.components.PlatformBadge
import com.universalworkspace.app.ui.components.PrismLockup
import com.universalworkspace.app.ui.components.RenameWindowDialog
import com.universalworkspace.app.ui.components.StgBrandBadge
import com.universalworkspace.app.ui.components.UnsupportedWebViewBanner
import com.universalworkspace.app.ui.theme.PrismRadius
import com.universalworkspace.app.ui.theme.PrismTheme
import com.universalworkspace.app.ui.theme.PrismType

/**
 * Persistent AI Account Shortcuts Home Screen ("Anodized Instrument" edition).
 *
 * Closing Prism never removes accounts or deletes sessions. Every configured / signed-in
 * AI account remains here as a 1-tap restoration shortcut card with its isolated Chromium
 * profile preserved until the user explicitly chooses permanent removal.
 */
@Composable
fun HomeShortcutsScreen(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val context = LocalContext.current
    var renamingWindow by remember { mutableStateOf<WorkspaceWindow?>(null) }
    var closingWindow by remember { mutableStateOf<WorkspaceWindow?>(null) }
    var pendingCreatePlatform by remember { mutableStateOf<PlatformSpec?>(null) }

    val savedWindows = state.savedHomeWindows
    val signedInCount = remember(savedWindows) { savedWindows.count { it.hasSession } }
    val openCount = remember(state.windows) { state.openStageWindows.size }
    val multiProfile = state.capabilities?.multiProfileSupported ?: true

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.navigateTo(AppDestination.DIRECTORY) },
                containerColor = palette.accent,
                contentColor = palette.onAccent,
                shape = RoundedCornerShape(PrismRadius.panel)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add isolated account window")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Anodized Instrument Header
            Column(modifier = Modifier.fillMaxWidth().background(palette.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PrismLockup(symbolSize = 30.dp, showStgDivision = false)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(PrismRadius.control))
                                .clickable { viewModel.navigateTo(AppDestination.MULTI_ACCOUNTS) },
                            color = palette.surfaceCard,
                            border = BorderStroke(1.dp, palette.borderStrong),
                            shape = RoundedCornerShape(PrismRadius.control)
                        ) {
                            Text(
                                text = "ACCTS",
                                style = PrismType.monoMicro,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        if (state.windows.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(PrismRadius.control))
                                    .clickable { viewModel.navigateTo(AppDestination.MANAGER) },
                                color = palette.surfaceCard,
                                border = BorderStroke(1.dp, palette.borderStrong),
                                shape = RoundedCornerShape(PrismRadius.control)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Layers,
                                        contentDescription = "Manage windows",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "WIN",
                                        style = PrismType.monoMicro,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                        StgBrandBadge()
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
            }

            if (savedWindows.isEmpty()) {
                HomeEmptyState(
                    onQuickAdd = { pendingCreatePlatform = it },
                    onBrowseDirectory = { viewModel.navigateTo(AppDestination.DIRECTORY) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    state.capabilities?.let { caps ->
                        if (!caps.multiProfileSupported) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                UnsupportedWebViewBanner(versionName = caps.webViewVersionName)
                            }
                        }
                    }

                    // Persistent Workspace Status Strip
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "PRISM / SAVED SHORTCUTS",
                                        style = PrismType.sectionKicker,
                                        color = palette.accent
                                    )
                                    Text(
                                        text = "Persistent AI Accounts",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = palette.textPrimary
                                    )
                                }
                                Text(
                                    text = "${savedWindows.size.toString().padStart(2, '0')} SAVED · $signedInCount ACTIVE",
                                    style = PrismType.monoMicro,
                                    color = palette.textSecondary
                                )
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.surface,
                                shape = RoundedCornerShape(PrismRadius.control),
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = palette.success,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Closing Prism keeps all accounts & sessions saved. Tap any card to restore instantly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (openCount > 0) {
                                        Text(
                                            text = "$openCount OPEN",
                                            style = PrismType.monoMicro,
                                            color = palette.accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(PrismRadius.micro))
                                                .clickable { viewModel.navigateTo(AppDestination.WORKSPACE) }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Individual Account Shortcut Cards
                    items(savedWindows, key = { it.id }) { win ->
                        val platform = PlatformCatalog.findById(win.platformId, state.customPlatforms)
                        val monogram = platform?.monogram ?: PlatformCatalog.monogramForName(win.title)
                        val runtime = state.runtimeMap[win.id]
                        val isWarm = runtime?.status == WindowRuntimeStatus.LIVE || runtime?.status == WindowRuntimeStatus.VISIBLE
                        val isActive = win.id == state.activeWindow?.id && win.isOpenInStage

                        AccountShortcutCard(
                            window = win,
                            monogram = monogram,
                            isActive = isActive,
                            isWarm = isWarm,
                            isMultiProfileSupported = multiProfile,
                            onRestore = { viewModel.restoreWindowFromHome(win) },
                            onPinToPhoneHome = { viewModel.pinShortcutToPhoneHome(context, win) },
                            onParkOrShow = {
                                if (win.isOpenInStage) viewModel.parkWindowToHome(win)
                                else viewModel.restoreWindowFromHome(win)
                            },
                            onTogglePin = { viewModel.togglePin(win) },
                            onRename = { renamingWindow = win },
                            onDuplicate = { viewModel.duplicateWindowIsolated(win) },
                            onClearData = { viewModel.clearSingleWindowData(win, reloadAfter = false) },
                            onRemove = { closingWindow = win }
                        )
                    }

                    // Quick Launch Row for adding more independent AI accounts
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            modifier = Modifier.padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = palette.border)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ADD ANOTHER ACCOUNT",
                                    style = PrismType.sectionKicker,
                                    color = palette.textTertiary
                                )
                                Text(
                                    text = "ALL APPS →",
                                    style = PrismType.monoMicro,
                                    color = palette.accent,
                                    modifier = Modifier.clickable { viewModel.navigateTo(AppDestination.DIRECTORY) }
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PlatformCatalog.builtInPlatforms.filter { it.category == AppCategory.AI }.take(6), key = { it.id }) { platform ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(PrismRadius.control))
                                            .clickable { pendingCreatePlatform = platform },
                                        color = palette.surface,
                                        border = BorderStroke(1.dp, palette.border),
                                        shape = RoundedCornerShape(PrismRadius.control)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            PlatformBadge(
                                                monogram = platform.monogram,
                                                accentColorHex = platform.accentColorHex,
                                                size = 20.dp,
                                                cornerRadius = PrismRadius.micro,
                                                platformId = platform.id
                                            )
                                            Text(
                                                text = platform.name.substringBefore(" "),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textPrimary
                                            )
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = palette.textTertiary,
                                                modifier = Modifier.size(13.dp)
                                            )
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

    renamingWindow?.let { win ->
        RenameWindowDialog(
            window = win,
            onRename = { t, l -> viewModel.renameWindow(win.id, t, l) },
            onDismiss = { renamingWindow = null }
        )
    }

    closingWindow?.let { win ->
        CloseWindowDialog(
            window = win,
            onParkToHome = { viewModel.parkWindowToHome(win) },
            onDeletePermanently = { wipe -> viewModel.closeWindow(win, wipe) },
            onDismiss = { closingWindow = null }
        )
    }

    pendingCreatePlatform?.let { platform ->
        val existingCount = state.windows.count { it.platformId == platform.id }
        CreateWindowDialog(
            platform = platform,
            suggestedAccountNumber = existingCount + 1,
            onCreate = { label, title, ua ->
                viewModel.createWindow(platform, label, title, userAgentMode = ua, openImmediately = true)
            },
            onDismiss = { pendingCreatePlatform = null }
        )
    }
}

@Composable
private fun AccountShortcutCard(
    window: WorkspaceWindow,
    monogram: String,
    isActive: Boolean,
    isWarm: Boolean,
    isMultiProfileSupported: Boolean,
    onRestore: () -> Unit,
    onPinToPhoneHome: () -> Unit,
    onParkOrShow: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onClearData: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = PrismTheme.palette
    var menuExpanded by remember { mutableStateOf(false) }

    val statusText = when {
        window.hasSession -> "SIGNED IN"
        isWarm -> "WARM"
        window.isOpenInStage -> "OPEN"
        else -> "SAVED"
    }
    val statusColor = when {
        window.hasSession -> palette.success
        isWarm || isActive -> palette.accent
        else -> palette.textTertiary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PrismRadius.panel))
            .clickable(onClick = onRestore),
        color = palette.surface,
        shape = RoundedCornerShape(PrismRadius.panel),
        border = BorderStroke(
            width = if (isActive) 1.25.dp else 1.dp,
            color = if (isActive) palette.accent else palette.border
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Precision top datum accent rule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        when {
                            isActive -> palette.accent
                            window.hasSession -> palette.success.copy(alpha = 0.72f)
                            else -> palette.border
                        }
                    )
            )
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PlatformBadge(
                        monogram = monogram,
                        accentColorHex = window.accentColorHex,
                        size = 38.dp,
                        cornerRadius = PrismRadius.control,
                        platformId = window.platformId,
                        isActive = isActive
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (window.isPinned) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = palette.accent,
                                modifier = Modifier
                                    .padding(end = 2.dp)
                                    .size(13.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "Shortcut options",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(17.dp)) },
                                    text = { Text("Open & Restore") },
                                    onClick = { menuExpanded = false; onRestore() }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.AddToHomeScreen, null, modifier = Modifier.size(17.dp)) },
                                    text = { Text("Pin to Phone Home") },
                                    onClick = { menuExpanded = false; onPinToPhoneHome() }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(17.dp)) },
                                    text = { Text(if (window.isOpenInStage) "Park to Home (Keep Login)" else "Show in Stage") },
                                    onClick = { menuExpanded = false; onParkOrShow() }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null, modifier = Modifier.size(17.dp)) },
                                    text = { Text(if (window.isPinned) "Unpin from First" else "Pin First") },
                                    onClick = { menuExpanded = false; onTogglePin() }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(17.dp)) },
                                    text = { Text("Rename Shortcut") },
                                    onClick = { menuExpanded = false; onRename() }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(17.dp)) },
                                    text = { Text("Duplicate Isolated") },
                                    onClick = { menuExpanded = false; onDuplicate() }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null, tint = palette.warning, modifier = Modifier.size(17.dp)) },
                                    text = { Text("Clear Session Data", color = palette.warning) },
                                    onClick = { menuExpanded = false; onClearData() }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.DeleteForever, null, tint = palette.danger, modifier = Modifier.size(17.dp)) },
                                    text = { Text("Remove Permanently…", color = palette.danger) },
                                    onClick = { menuExpanded = false; onRemove() }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = window.accountLabel.ifBlank { window.safeHost },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(color = palette.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(statusColor)
                        )
                        Text(
                            text = statusText,
                            style = PrismType.monoMicro,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isMultiProfileSupported) "P·${window.shortProfileTag}" else "SHARED",
                        style = PrismType.monoMicro,
                        color = if (isMultiProfileSupported) palette.textTertiary else palette.warning
                    )
                }

                Text(
                    text = "${formatRelativeTime(window.lastActiveAt)} · ${window.safeHost}",
                    style = PrismType.monoMicro,
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeEmptyState(
    onQuickAdd: (PlatformSpec) -> Unit,
    onBrowseDirectory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PRISM / PERSISTENT WORKSPACE",
                style = PrismType.sectionKicker,
                color = palette.accent
            )
            Text(
                text = "Every signed-in AI account stays pinned here.",
                style = MaterialTheme.typography.displaySmall,
                color = palette.textPrimary
            )
            Text(
                text = "Run multiple Claude, ChatGPT, Gemini, Perplexity, and Grok accounts simultaneously in isolated Chromium profiles. Closing the app never signs out or deletes your windows.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "CREATE FIRST SHORTCUT",
                style = PrismType.sectionKicker,
                color = palette.textTertiary
            )
            PlatformCatalog.builtInPlatforms.filter { it.category == AppCategory.AI }.take(5).forEach { platform ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(PrismRadius.panel))
                        .clickable { onQuickAdd(platform) },
                    color = palette.surface,
                    shape = RoundedCornerShape(PrismRadius.panel),
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlatformBadge(
                            monogram = platform.monogram,
                            accentColorHex = platform.accentColorHex,
                            size = 34.dp,
                            cornerRadius = PrismRadius.control,
                            platformId = platform.id
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = platform.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = platform.url.removePrefix("https://"),
                                style = PrismType.monoMicro,
                                color = palette.textTertiary
                            )
                        }
                        Text(
                            text = "+ ADD",
                            style = PrismType.monoMicro,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onBrowseDirectory,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(PrismRadius.control),
                modifier = Modifier.weight(1f)
            ) {
                Text("OPEN DIRECTORY", style = PrismType.monoMicro, color = palette.onAccent)
            }
            OutlinedButton(
                onClick = { onQuickAdd(PlatformCatalog.builtInPlatforms.filter { it.category == AppCategory.AI }.first()) },
                shape = RoundedCornerShape(PrismRadius.control)
            ) {
                Spacer(Modifier.width(2.dp))
                Text("+ CLAUDE", style = PrismType.monoMicro, color = palette.textPrimary)
            }
        }
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "READY"
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1L -> "NOW"
        mins < 60L -> "${mins}M AGO"
        hours < 24L -> "${hours}H AGO"
        days < 7L -> "${days}D AGO"
        else -> "${days / 7L}W AGO"
    }
}
