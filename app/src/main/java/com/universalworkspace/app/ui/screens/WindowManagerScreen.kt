package com.universalworkspace.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import com.universalworkspace.app.AppDestination
import com.universalworkspace.app.WorkspaceUiState
import com.universalworkspace.app.WorkspaceViewModel
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.UserAgentMode
import com.universalworkspace.app.data.WindowRuntimeStatus
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.ui.components.AccountSelectorSheet
import com.universalworkspace.app.ui.components.CloseWindowDialog
import com.universalworkspace.app.ui.components.IsolationPill
import com.universalworkspace.app.ui.components.PlatformBadge
import com.universalworkspace.app.ui.components.RenameWindowDialog
import com.universalworkspace.app.ui.components.StatusDot
import com.universalworkspace.app.ui.theme.PrismTheme

@Composable
fun WindowManagerScreen(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val context = androidx.compose.ui.platform.LocalContext.current
    var query by remember { mutableStateOf("") }
    var platformFilter by remember { mutableStateOf<String?>(null) }
    var renamingWindow by remember { mutableStateOf<WorkspaceWindow?>(null) }
    var closingWindow by remember { mutableStateOf<WorkspaceWindow?>(null) }
    var accountSelectorWindowId by remember { mutableStateOf<String?>(null) }

    val filteredWindows = remember(state.windows, query, platformFilter) {
        state.windows.filter { w ->
            val matchesPlatform = platformFilter == null || w.platformId == platformFilter
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                w.displayLabel.contains(q, ignoreCase = true) ||
                w.safeHost.contains(q, ignoreCase = true) ||
                w.profileName.contains(q, ignoreCase = true)
            matchesPlatform && matchesQuery
        }
    }

    val usedPlatformIds = remember(state.windows) {
        state.windows.map { it.platformId }.distinct()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.navigateTo(AppDestination.DIRECTORY) },
                containerColor = palette.accent,
                contentColor = palette.onAccent,
                shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add window")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Editorial Instrument Top Bar
            Column(modifier = Modifier.fillMaxWidth().background(palette.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppDestination.HOME) },
                        modifier = Modifier.size(34.dp).padding(end = 6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home Shortcuts",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "PRISM / WINDOWS",
                            style = com.universalworkspace.app.ui.theme.PrismType.sectionKicker,
                            color = palette.accent
                        )
                        val metrics = state.poolMetrics
                        Text(
                            text = if (metrics != null) {
                                "${state.windows.size.toString().padStart(2, '0')} TOTAL · ${metrics.liveCount} WARM · ${metrics.availableRamMb} MB FREE"
                            } else {
                                "${state.windows.size.toString().padStart(2, '0')} ISOLATED SESSIONS"
                            },
                            style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control))
                            .clickable(enabled = state.windows.size > 1) { viewModel.sleepHiddenWindowsNow() },
                        color = palette.surfaceCard,
                        border = BorderStroke(1.dp, palette.borderStrong),
                        shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Bedtime, "Sleep hidden", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                            Text("SLEEP", style = com.universalworkspace.app.ui.theme.PrismType.monoMicro, color = palette.textPrimary)
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search windows, accounts, or domains…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )

            if (usedPlatformIds.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = platformFilter == null,
                            onClick = { platformFilter = null },
                            label = { Text("All (${state.windows.size})") }
                        )
                    }
                    items(usedPlatformIds) { pid ->
                        val platform = PlatformCatalog.findById(pid, state.customPlatforms)
                        val count = state.windows.count { it.platformId == pid }
                        FilterChip(
                            selected = platformFilter == pid,
                            onClick = { platformFilter = if (platformFilter == pid) null else pid },
                            label = { Text("${platform?.name ?: pid} ($count)") }
                        )
                    }
                }
            }

            if (filteredWindows.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("No windows found", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            "Create an isolated account window from the directory to start.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        OutlinedButton(onClick = { viewModel.navigateTo(AppDestination.DIRECTORY) }) {
                            Text("Open App Directory")
                        }
                    }
                }
            } else {
                val multiProfile = state.capabilities?.multiProfileSupported ?: true
                var draggingId by remember { mutableStateOf<String?>(null) }
                var dragOffsetY by remember { mutableStateOf(0f) }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(filteredWindows, key = { _, w -> w.id }) { index, win ->
                        val runtime = state.runtimeMap[win.id]
                        val status = runtime?.status ?: WindowRuntimeStatus.IDLE
                        val isActive = win.id == state.activeWindow?.id && win.isOpenInStage
                        val isVisible = state.effectiveVisibleWindows.any { it.id == win.id }
                        val platform = PlatformCatalog.findById(win.platformId, state.customPlatforms)
                        val canReorder = platformFilter == null && query.isBlank()
                        val isDragging = draggingId == win.id

                        val latestIndex by androidx.compose.runtime.rememberUpdatedState(index)
                        val latestCount by androidx.compose.runtime.rememberUpdatedState(filteredWindows.size)

                        WindowManagerCard(
                            window = win,
                            monogram = platform?.monogram ?: PlatformCatalog.monogramForName(win.title),
                            status = status,
                            pageTitle = runtime?.pageTitle.orEmpty(),
                            isActive = isActive,
                            isVisible = isVisible,
                            isMultiProfileSupported = multiProfile,
                            canMoveUp = canReorder && index > 0,
                            canMoveDown = canReorder && index < filteredWindows.lastIndex,
                            canDragReorder = canReorder && filteredWindows.size > 1,
                            isDragging = isDragging,
                            dragOffsetY = if (isDragging) dragOffsetY else 0f,
                            onDragStart = {
                                draggingId = win.id
                                dragOffsetY = 0f
                            },
                            onDragDelta = { deltaY ->
                                dragOffsetY += deltaY
                                val threshold = 135f
                                if (dragOffsetY < -threshold && latestIndex > 0) {
                                    viewModel.reorderWindows(latestIndex, latestIndex - 1)
                                    dragOffsetY += threshold
                                } else if (dragOffsetY > threshold && latestIndex < latestCount - 1) {
                                    viewModel.reorderWindows(latestIndex, latestIndex + 1)
                                    dragOffsetY -= threshold
                                }
                            },
                            onDragEnd = {
                                draggingId = null
                                dragOffsetY = 0f
                            },
                            onOpen = { viewModel.openWindowFromManager(win.id) },
                            onMoveUp = { viewModel.moveWindow(win.id, -1) },
                            onMoveDown = { viewModel.moveWindow(win.id, 1) },
                            onTogglePin = { viewModel.togglePin(win) },
                            onToggleLock = { viewModel.toggleWindowLocked(win) },
                            onOpenAccountSelector = if (win.isMultiAccountWindow) {
                                { accountSelectorWindowId = win.id }
                            } else null,
                            onPinToPhoneHome = { viewModel.pinShortcutToPhoneHome(context, win) },
                            onParkToHome = { viewModel.parkWindowToHome(win) },
                            onRename = { renamingWindow = win },
                            onDuplicate = { viewModel.duplicateWindowIsolated(win) },
                            onToggleUa = {
                                val next = if (win.userAgentMode == UserAgentMode.DESKTOP) UserAgentMode.DEFAULT else UserAgentMode.DESKTOP
                                viewModel.setWindowUserAgentMode(win.id, next)
                            },
                            onClearData = { viewModel.clearSingleWindowData(win) },
                            onClose = { closingWindow = win }
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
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

    accountSelectorWindowId?.let { targetId ->
        val win = state.windows.firstOrNull { it.id == targetId && it.isMultiAccountWindow }
        if (win != null) {
            AccountSelectorSheet(
                window = win,
                platformAccounts = state.accounts.filter { it.platformId == win.platformId },
                onSelectAccount = { acct -> viewModel.switchWindowAccount(win, acct) },
                onCreateAndAssign = { name -> viewModel.createAccountAndSwitch(win, name) },
                onChangeMode = { mode -> viewModel.setWindowAssignmentMode(win, mode) },
                onToggleLock = { viewModel.toggleWindowLocked(win) },
                onDismiss = { accountSelectorWindowId = null }
            )
        }
    }
}

@Composable
private fun WindowManagerCard(
    window: WorkspaceWindow,
    monogram: String,
    status: WindowRuntimeStatus,
    pageTitle: String,
    isActive: Boolean,
    isVisible: Boolean,
    isMultiProfileSupported: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canDragReorder: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenAccountSelector: (() -> Unit)?,
    onPinToPhoneHome: () -> Unit,
    onParkToHome: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleUa: () -> Unit,
    onClearData: () -> Unit,
    onClose: () -> Unit
) {
    val palette = PrismTheme.palette
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 0f)
            .offset { IntOffset(0, dragOffsetY.roundToInt()) }
            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel))
            .clickable { onOpen() },
        color = if (isDragging) palette.surfaceElevated else palette.surface,
        shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isDragging -> palette.accent
                isActive -> palette.accent.copy(alpha = 0.78f)
                else -> palette.border
            }
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canDragReorder && !window.isLocked) {
                    Box(
                        modifier = Modifier
                            .size(width = 24.dp, height = 40.dp)
                            .pointerInput(window.id) {
                                detectDragGestures(
                                    onDragStart = { onDragStart() },
                                    onDragEnd = { onDragEnd() },
                                    onDragCancel = { onDragEnd() },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        onDragDelta(drag.y)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = "Drag to reorder",
                            tint = if (isDragging) palette.accent else palette.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                PlatformBadge(
                    monogram = monogram,
                    accentColorHex = window.accentColorHex,
                    size = 40.dp,
                    cornerRadius = com.universalworkspace.app.ui.theme.PrismRadius.control,
                    platformId = window.platformId,
                    isActive = isActive
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = window.displayLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (window.isPinned) {
                            Icon(Icons.Rounded.PushPin, "Pinned", tint = palette.accent, modifier = Modifier.size(13.dp))
                        }
                        if (window.isLocked) {
                            Icon(Icons.Rounded.Lock, "Locked", tint = palette.warning, modifier = Modifier.size(13.dp))
                        }
                    }
                    Text(
                        text = if (pageTitle.isNotBlank() && pageTitle != window.title) {
                            "$pageTitle · ${window.safeHost}"
                        } else {
                            window.safeHost
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusDot(status = status, size = 6.dp)
                        Text(
                            text = when {
                                isVisible -> "Visible in stage"
                                !window.isOpenInStage && window.hasSession -> "Saved · Signed in"
                                !window.isOpenInStage -> "Saved on Home"
                                window.hasSession -> "${status.label} · Signed in"
                                else -> status.label
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (window.hasSession) palette.success else palette.textTertiary
                        )
                        IsolationPill(
                            profileTag = "P:${window.shortProfileTag}",
                            isIsolated = isMultiProfileSupported
                        )
                        if (window.isMultiAccountWindow) {
                            Surface(
                                color = palette.accentSoft,
                                shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro),
                                border = BorderStroke(0.6.dp, palette.accent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = window.accountAssignmentMode.shortLabel,
                                    style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.MoreVert, "More actions", tint = palette.textSecondary)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        if (window.isMultiAccountWindow && onOpenAccountSelector != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, null, tint = palette.accent, modifier = Modifier.size(18.dp)) },
                                text = { Text("Account Assignment (${window.accountAssignmentMode.shortLabel})", color = palette.accent) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenAccountSelector()
                                }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    if (window.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = { Text(if (window.isLocked) "Unlock Window" else "Lock Window") },
                            onClick = {
                                menuExpanded = false
                                onToggleLock()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp)) },
                            text = { Text("Rename Window") },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                            text = { Text("Duplicate (New Isolated Session)") },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null, modifier = Modifier.size(18.dp)) },
                            text = { Text(if (window.isPinned) "Unpin" else "Pin to Front") },
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.AddToHomeScreen, null, modifier = Modifier.size(18.dp)) },
                            text = { Text("Pin Shortcut to Phone Home") },
                            onClick = {
                                menuExpanded = false
                                onPinToPhoneHome()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    if (window.userAgentMode == UserAgentMode.DESKTOP) Icons.Rounded.Smartphone else Icons.Rounded.DesktopWindows,
                                    null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = {
                                Text(if (window.userAgentMode == UserAgentMode.DESKTOP) "Mobile Site Mode" else "Desktop Site Mode")
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleUa()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null, tint = palette.warning, modifier = Modifier.size(18.dp)) },
                            text = { Text("Clear This Account's Data", color = palette.warning) },
                            onClick = {
                                menuExpanded = false
                                onClearData()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Close, null, tint = palette.danger, modifier = Modifier.size(18.dp)) },
                            text = { Text("Remove Account Permanently…", color = palette.danger) },
                            onClick = {
                                menuExpanded = false
                                onClose()
                            }
                        )
                    }
                }
            }

            // Quick action strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            "Move earlier",
                            tint = if (canMoveUp) palette.textSecondary else palette.border,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            "Move later",
                            tint = if (canMoveDown) palette.textSecondary else palette.border,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (window.userAgentMode == UserAgentMode.DESKTOP) "Desktop" else "Mobile",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDuplicate() },
                        color = palette.surfaceElevated,
                        border = BorderStroke(0.8.dp, palette.border),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "+ Account",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (window.isOpenInStage) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onParkToHome() },
                            color = palette.surfaceCard,
                            border = BorderStroke(0.8.dp, palette.borderStrong),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Park",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpen() },
                            color = palette.accentSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Restore",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
