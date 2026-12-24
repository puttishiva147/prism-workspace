package com.universalworkspace.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalworkspace.app.AppDestination
import com.universalworkspace.app.WorkspaceUiState
import com.universalworkspace.app.WorkspaceViewModel
import com.universalworkspace.app.data.GestureMode
import com.universalworkspace.app.data.LayoutMath
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.PlatformSpec
import com.universalworkspace.app.data.SplitLayoutRatios
import com.universalworkspace.app.data.WindowRuntimeInfo
import com.universalworkspace.app.data.WindowRuntimeStatus
import com.universalworkspace.app.data.WorkspaceLayoutMode
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.ui.components.AccountSelectorSheet
import com.universalworkspace.app.ui.components.CreateWindowDialog
import com.universalworkspace.app.ui.components.IsolationPill
import com.universalworkspace.app.ui.components.LayoutPickerSheet
import com.universalworkspace.app.ui.components.PlatformBadge
import com.universalworkspace.app.ui.components.PrismLogoMark
import com.universalworkspace.app.ui.components.StatusDot
import com.universalworkspace.app.ui.components.StgBrandBadge
import com.universalworkspace.app.ui.components.UnsupportedWebViewBanner
import com.universalworkspace.app.ui.components.WebWindowPane
import com.universalworkspace.app.ui.theme.PrismTheme
import kotlinx.coroutines.launch

@Composable
fun WorkspaceScreen(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel,
    darkModePreferred: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val context = LocalContext.current
    var showLayoutSheet by remember { mutableStateOf(false) }
    var pendingCreatePlatform by remember { mutableStateOf<PlatformSpec?>(null) }
    var accountSelectorWindowId by remember { mutableStateOf<String?>(null) }

    val activeWindow = state.activeWindow
    val multiProfileSupported = state.capabilities?.multiProfileSupported ?: true

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Collapsible premium native workspace header (NOT a traditional browser address bar!)
        AnimatedVisibility(visible = !state.headerCollapsed) {
            WorkspaceHeaderBar(
                activeWindow = activeWindow,
                windowCount = state.windows.size,
                layoutMode = state.preferences.currentLayout,
                isMultiProfileSupported = multiProfileSupported,
                isMaximized = state.maximizedPaneWindowId != null,
                onOpenManager = { viewModel.navigateTo(AppDestination.MANAGER) },
                onOpenDirectory = { viewModel.navigateTo(AppDestination.DIRECTORY) },
                onOpenLayoutPicker = { showLayoutSheet = true },
                onRestoreSplit = {
                    activeWindow?.let { viewModel.toggleMaximizePane(it.id) }
                },
                onOpenSettings = { viewModel.navigateTo(AppDestination.SETTINGS) },
                onCollapse = { viewModel.toggleHeaderCollapsed() }
            )
        }

        if (state.headerCollapsed) {
            // Ultra-minimal floating expand pill bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = activeWindow?.displayLabel ?: "Prism Workspace",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { showLayoutSheet = true }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Splitscreen, "Layout", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = { viewModel.navigateTo(AppDestination.MANAGER) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Layers, "Windows", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = { viewModel.toggleHeaderCollapsed() }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Expand Header", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        val caps = state.capabilities
        if (caps != null && !caps.multiProfileSupported) {
            UnsupportedWebViewBanner(
                versionName = caps.webViewVersionName,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Slim swipeable window indicator strip (always shows live/sleeping states & lets users switch effortlessly)
        val stageWindows = state.openStageWindows
        if (stageWindows.isNotEmpty() && state.preferences.showWindowIndicatorStrip) {
            WindowIndicatorStrip(
                windows = stageWindows,
                activeWindowId = activeWindow?.id,
                visibleWindowIds = state.effectiveVisibleWindows.map { it.id }.toSet(),
                runtimeMap = state.runtimeMap,
                gestureEnabled = state.preferences.gestureMode != GestureMode.BUTTONS_ONLY,
                onSelectWindow = { viewModel.selectWindow(it) },
                onSwipeDelta = { delta -> viewModel.swipeRelativeWindow(delta) },
                onAddClick = { viewModel.navigateTo(AppDestination.DIRECTORY) }
            )
        }

        // Main Interactive Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (state.windows.isEmpty()) {
                EmptyWorkspaceOnboarding(
                    onQuickAdd = { platform -> pendingCreatePlatform = platform },
                    onBrowseDirectory = { viewModel.navigateTo(AppDestination.DIRECTORY) }
                )
            } else if (stageWindows.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PrismLogoMark(size = 44.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "${state.savedHomeWindows.size} Saved Account(s) Ready",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "All your sessions and logins are safely preserved on Home. Tap a shortcut to restore it live.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.navigateTo(AppDestination.HOME) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control)
                    ) {
                        Text("OPEN SAVED SHORTCUTS", style = com.universalworkspace.app.ui.theme.PrismType.monoMicro, color = palette.onAccent)
                    }
                }
            } else if (state.preferences.currentLayout == WorkspaceLayoutMode.SINGLE || state.maximizedPaneWindowId != null) {
                SingleWindowWorkspace(
                    state = state.copy(windows = stageWindows),
                    viewModel = viewModel,
                    darkModePreferred = darkModePreferred,
                    multiProfileSupported = multiProfileSupported,
                    onOpenExternal = { url -> viewModel.openInCustomTab(context, url) },
                    onOpenAccountSelector = { win -> accountSelectorWindowId = win.id }
                )
            } else if (state.preferences.currentLayout == WorkspaceLayoutMode.FREEFORM) {
                FreeformWorkspaceView(
                    windows = stageWindows,
                    boundsMap = state.freeformBounds,
                    activeWindowId = activeWindow?.id,
                    runtimeMap = state.runtimeMap,
                    darkModePreferred = darkModePreferred,
                    viewModel = viewModel,
                    onOpenExternal = { url -> viewModel.openInCustomTab(context, url) }
                )
            } else {
                SplitWorkspaceContent(
                    visibleWindows = state.effectiveVisibleWindows,
                    allWindows = stageWindows,
                    layoutMode = state.preferences.currentLayout,
                    ratios = state.ratios,
                    activeWindowId = activeWindow?.id,
                    runtimeMap = state.runtimeMap,
                    isMultiProfileSupported = multiProfileSupported,
                    darkModePreferred = darkModePreferred,
                    viewModel = viewModel,
                    onUpdateRatios = { newRatios, persist -> viewModel.updateSplitRatios(newRatios, persist) },
                    onAddWindowClick = { viewModel.navigateTo(AppDestination.DIRECTORY) },
                    onOpenExternal = { url -> viewModel.openInCustomTab(context, url) },
                    onOpenAccountSelector = { win -> accountSelectorWindowId = win.id }
                )
            }
        }
    }

    if (showLayoutSheet) {
        LayoutPickerSheet(
            currentLayout = state.preferences.currentLayout,
            windowCount = state.windows.size,
            onSelect = { mode -> viewModel.setLayoutMode(mode) },
            onDismiss = { showLayoutSheet = false }
        )
    }

    pendingCreatePlatform?.let { platform ->
        val existingCount = state.windows.count { it.platformId == platform.id }
        CreateWindowDialog(
            platform = platform,
            suggestedAccountNumber = existingCount + 1,
            onCreate = { label, title, uaMode ->
                viewModel.createWindow(platform, label, title, platform.accentColorHex, uaMode)
            },
            onDismiss = { pendingCreatePlatform = null }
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
private fun WorkspaceHeaderBar(
    activeWindow: WorkspaceWindow?,
    windowCount: Int,
    layoutMode: WorkspaceLayoutMode,
    isMultiProfileSupported: Boolean,
    isMaximized: Boolean,
    onOpenManager: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenLayoutPicker: () -> Unit,
    onRestoreSplit: () -> Unit,
    onOpenSettings: () -> Unit,
    onCollapse: () -> Unit
) {
    val palette = PrismTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeWindow != null) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control))
                        .clickable { onOpenManager() }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlatformBadge(
                        monogram = PlatformCatalog.monogramForName(activeWindow.title),
                        accentColorHex = activeWindow.accentColorHex,
                        size = 32.dp,
                        cornerRadius = com.universalworkspace.app.ui.theme.PrismRadius.control,
                        platformId = activeWindow.platformId,
                        isActive = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeWindow.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeWindow.accountLabel.ifBlank {
                                    activeWindow.safeHost.ifBlank { "SESSION" }
                                }.uppercase(),
                                style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isMultiProfileSupported) {
                                IsolationPill(profileTag = "P·${activeWindow.shortProfileTag.take(4)}")
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenDirectory() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrismLogoMark(size = 30.dp)
                    Column {
                        Text(
                            text = "PRISM",
                            style = com.universalworkspace.app.ui.theme.PrismType.wordmark,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "MULTI-WINDOW WORKSPACE · STG",
                            style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                            color = palette.textTertiary
                        )
                    }
                }
            }

            if (isMaximized) {
                IconButton(onClick = onRestoreSplit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.CloseFullscreen, "Exit maximize", tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }

            // Sharp architectural layout trigger
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control))
                    .clickable { onOpenLayoutPicker() },
                color = if (layoutMode != WorkspaceLayoutMode.SINGLE) palette.accent else palette.surfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (layoutMode != WorkspaceLayoutMode.SINGLE) palette.accent else palette.borderStrong
                ),
                shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Splitscreen,
                        contentDescription = "Layout mode",
                        tint = if (layoutMode != WorkspaceLayoutMode.SINGLE) palette.onAccent else palette.textPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (layoutMode == WorkspaceLayoutMode.SINGLE) "LAYOUT" else layoutMode.shortLabel.uppercase(),
                        style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                        fontWeight = FontWeight.Bold,
                        color = if (layoutMode != WorkspaceLayoutMode.SINGLE) palette.onAccent else palette.textPrimary
                    )
                }
            }

            if (windowCount > 0) {
                IconButton(onClick = onCollapse, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        "Full-screen focus mode",
                        tint = palette.textTertiary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
    }
}

@Composable
private fun WindowIndicatorStrip(
    windows: List<WorkspaceWindow>,
    activeWindowId: String?,
    visibleWindowIds: Set<String>,
    runtimeMap: Map<String, WindowRuntimeInfo>,
    gestureEnabled: Boolean,
    onSelectWindow: (String) -> Unit,
    onSwipeDelta: (Int) -> Unit,
    onAddClick: () -> Unit
) {
    val palette = PrismTheme.palette
    val listState = rememberLazyListState()
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val activeIndex = windows.indexOfFirst { it.id == activeWindowId }.coerceAtLeast(0)
    LaunchedEffect(activeIndex) {
        if (windows.isNotEmpty()) {
            listState.animateScrollToItem(activeIndex.coerceIn(0, windows.lastIndex))
        }
    }

    Column(modifier = Modifier.fillMaxWidth().background(palette.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .then(
                    if (gestureEnabled && windows.size > 1) {
                        Modifier.pointerInput(windows.size, activeWindowId) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccum = 0f },
                                onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                                onDragEnd = {
                                    if (dragAccum < -90f) onSwipeDelta(1)
                                    else if (dragAccum > 90f) onSwipeDelta(-1)
                                    dragAccum = 0f
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (windows.size > 1) {
                IconButton(
                    onClick = { onSwipeDelta(-1) },
                    enabled = activeIndex > 0,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous window",
                        tint = if (activeIndex > 0) palette.textSecondary else palette.borderStrong,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            LazyRow(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(windows, key = { _, w -> w.id }) { idx, win ->
                    val isActive = win.id == activeWindowId
                    val isVisible = win.id in visibleWindowIds
                    val status = runtimeMap[win.id]?.status ?: WindowRuntimeStatus.IDLE
                    val indexLabel = (idx + 1).toString().padStart(2, '0')

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (isActive) palette.surfaceElevated else Color.Transparent)
                            .clickable { onSelectWindow(win.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = indexLabel,
                                style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                                color = if (isActive) palette.accent else palette.textTertiary,
                                fontWeight = FontWeight.Bold
                            )
                            StatusDot(status = status, size = 4.5.dp)
                            Text(
                                text = win.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    isActive -> palette.textPrimary
                                    isVisible -> palette.textSecondary
                                    else -> palette.textTertiary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(palette.accent)
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .height(26.dp)
                            .padding(start = 4.dp)
                            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro))
                            .border(0.75.dp, palette.borderStrong, RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro))
                            .clickable { onAddClick() }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(13.dp))
                        Text("NEW", style = com.universalworkspace.app.ui.theme.PrismType.monoMicro, color = palette.textPrimary)
                    }
                }
            }
            if (windows.size > 1) {
                IconButton(
                    onClick = { onSwipeDelta(1) },
                    enabled = activeIndex < windows.lastIndex,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Next window",
                        tint = if (activeIndex < windows.lastIndex) palette.textSecondary else palette.borderStrong,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
    }
}

@Composable
private fun SingleWindowWorkspace(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel,
    darkModePreferred: Boolean,
    multiProfileSupported: Boolean,
    onOpenExternal: (String) -> Unit,
    onOpenAccountSelector: (WorkspaceWindow) -> Unit
) {
    val windows = state.windows
    if (windows.isEmpty()) return

    val activeIdx = windows.indexOfFirst { it.id == state.activeWindow?.id }.coerceAtLeast(0)
    val isMaximized = state.maximizedPaneWindowId != null

    if (state.preferences.gestureMode == GestureMode.FULL_PAGER && !isMaximized && windows.size > 1) {
        val pagerState = rememberPagerState(initialPage = activeIdx, pageCount = { windows.size })
        val scope = rememberCoroutineScope()

        LaunchedEffect(activeIdx) {
            if (pagerState.currentPage != activeIdx && activeIdx in windows.indices) {
                pagerState.animateScrollToPage(activeIdx)
            }
        }
        LaunchedEffect(pagerState.currentPage) {
            windows.getOrNull(pagerState.currentPage)?.let { target ->
                if (target.id != state.activeWindow?.id) {
                    viewModel.selectWindow(target.id)
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val win = windows[page]
            WebWindowPane(
                window = win,
                allWindows = windows,
                runtime = state.runtimeMap[win.id] ?: WindowRuntimeInfo(),
                isSplitPane = false,
                isFocused = page == pagerState.currentPage,
                isMaximized = false,
                isMultiProfileSupported = multiProfileSupported,
                showCompactHeader = state.preferences.compactPaneHeaders,
                darkModePreferred = darkModePreferred,
                obtainWebView = { w, dark -> viewModel.obtainWebView(w, dark) },
                onFocus = { scope.launch { pagerState.animateScrollToPage(page) } },
                onReload = { viewModel.reloadWindow(win.id) },
                onGoBack = { viewModel.goBack(win.id) },
                onGoHome = { viewModel.goHome(win) },
                onToggleMaximize = { viewModel.toggleMaximizePane(win.id) },
                onSwapWindow = {},
                onToggleUserAgent = {
                    val next = if (win.userAgentMode == com.universalworkspace.app.data.UserAgentMode.DESKTOP) {
                        com.universalworkspace.app.data.UserAgentMode.DEFAULT
                    } else {
                        com.universalworkspace.app.data.UserAgentMode.DESKTOP
                    }
                    viewModel.setWindowUserAgentMode(win.id, next)
                },
                onClearSingleWindowData = { viewModel.clearSingleWindowData(win) },
                onRecoverCrash = { viewModel.recoverCrashedWindow(win, darkModePreferred) },
                onOpenInExternalBrowser = onOpenExternal,
                onDuplicateIsolated = { viewModel.duplicateWindowIsolated(win) },
                onOpenAccountSelector = if (win.isMultiAccountWindow) {
                    { onOpenAccountSelector(win) }
                } else null,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val win = state.effectiveVisibleWindows.firstOrNull() ?: windows[activeIdx]
        var edgeDragAccum by remember { mutableFloatStateOf(0f) }

        Box(modifier = Modifier.fillMaxSize()) {
            WebWindowPane(
                window = win,
                allWindows = windows,
                runtime = state.runtimeMap[win.id] ?: WindowRuntimeInfo(),
                isSplitPane = false,
                isFocused = true,
                isMaximized = isMaximized,
                isMultiProfileSupported = multiProfileSupported,
                showCompactHeader = state.preferences.compactPaneHeaders,
                darkModePreferred = darkModePreferred,
                obtainWebView = { w, dark -> viewModel.obtainWebView(w, dark) },
                onFocus = {},
                onReload = { viewModel.reloadWindow(win.id) },
                onGoBack = { viewModel.goBack(win.id) },
                onGoHome = { viewModel.goHome(win) },
                onToggleMaximize = { viewModel.toggleMaximizePane(win.id) },
                onSwapWindow = {},
                onToggleUserAgent = {
                    val next = if (win.userAgentMode == com.universalworkspace.app.data.UserAgentMode.DESKTOP) {
                        com.universalworkspace.app.data.UserAgentMode.DEFAULT
                    } else {
                        com.universalworkspace.app.data.UserAgentMode.DESKTOP
                    }
                    viewModel.setWindowUserAgentMode(win.id, next)
                },
                onClearSingleWindowData = { viewModel.clearSingleWindowData(win) },
                onRecoverCrash = { viewModel.recoverCrashedWindow(win, darkModePreferred) },
                onOpenInExternalBrowser = onOpenExternal,
                onDuplicateIsolated = { viewModel.duplicateWindowIsolated(win) },
                onOpenAccountSelector = if (win.isMultiAccountWindow) {
                    { onOpenAccountSelector(win) }
                } else null,
                modifier = Modifier.fillMaxSize()
            )

            // Thin non-intrusive edge swipe rails so websites scroll with zero gesture conflict!
            if (state.preferences.gestureMode == GestureMode.STRIP_AND_EDGE && !isMaximized && windows.size > 1) {
                if (activeIdx > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(16.dp)
                            .pointerInput(win.id, windows.size) {
                                detectHorizontalDragGestures(
                                    onDragStart = { edgeDragAccum = 0f },
                                    onHorizontalDrag = { _, amt -> edgeDragAccum += amt },
                                    onDragEnd = {
                                        if (edgeDragAccum > 60f) viewModel.swipeRelativeWindow(-1)
                                        edgeDragAccum = 0f
                                    }
                                )
                            }
                    )
                }
                if (activeIdx < windows.lastIndex) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(16.dp)
                            .pointerInput(win.id, windows.size) {
                                detectHorizontalDragGestures(
                                    onDragStart = { edgeDragAccum = 0f },
                                    onHorizontalDrag = { _, amt -> edgeDragAccum += amt },
                                    onDragEnd = {
                                        if (edgeDragAccum < -60f) viewModel.swipeRelativeWindow(1)
                                        edgeDragAccum = 0f
                                    }
                                )
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun SplitWorkspaceContent(
    visibleWindows: List<WorkspaceWindow>,
    allWindows: List<WorkspaceWindow>,
    layoutMode: WorkspaceLayoutMode,
    ratios: SplitLayoutRatios,
    activeWindowId: String?,
    runtimeMap: Map<String, WindowRuntimeInfo>,
    isMultiProfileSupported: Boolean,
    darkModePreferred: Boolean,
    viewModel: WorkspaceViewModel,
    onUpdateRatios: (SplitLayoutRatios, Boolean) -> Unit,
    onAddWindowClick: () -> Unit,
    onOpenExternal: (String) -> Unit,
    onOpenAccountSelector: (WorkspaceWindow) -> Unit
) {
    val palette = PrismTheme.palette
    val density = LocalDensity.current

    @Composable
    fun paneOrPlaceholder(index: Int, modifier: Modifier) {
        val win = visibleWindows.getOrNull(index)
        if (win != null) {
            WebWindowPane(
                window = win,
                allWindows = allWindows,
                runtime = runtimeMap[win.id] ?: WindowRuntimeInfo(),
                isSplitPane = true,
                isFocused = win.id == activeWindowId,
                isMaximized = false,
                isMultiProfileSupported = isMultiProfileSupported,
                showCompactHeader = true,
                darkModePreferred = darkModePreferred,
                obtainWebView = { w, dark -> viewModel.obtainWebView(w, dark) },
                onFocus = { viewModel.selectWindow(win.id) },
                onReload = { viewModel.reloadWindow(win.id) },
                onGoBack = { viewModel.goBack(win.id) },
                onGoHome = { viewModel.goHome(win) },
                onToggleMaximize = { viewModel.toggleMaximizePane(win.id) },
                onSwapWindow = { replacement -> viewModel.assignWindowToPane(index, replacement.id) },
                onToggleUserAgent = {
                    val next = if (win.userAgentMode == com.universalworkspace.app.data.UserAgentMode.DESKTOP) {
                        com.universalworkspace.app.data.UserAgentMode.DEFAULT
                    } else {
                        com.universalworkspace.app.data.UserAgentMode.DESKTOP
                    }
                    viewModel.setWindowUserAgentMode(win.id, next)
                },
                onClearSingleWindowData = { viewModel.clearSingleWindowData(win) },
                onRecoverCrash = { viewModel.recoverCrashedWindow(win, darkModePreferred) },
                onOpenInExternalBrowser = onOpenExternal,
                onDuplicateIsolated = { viewModel.duplicateWindowIsolated(win) },
                onOpenAccountSelector = if (win.isMultiAccountWindow) {
                    { onOpenAccountSelector(win) }
                } else null,
                modifier = modifier
            )
        } else {
            Surface(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onAddWindowClick() },
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Add Isolated Window", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Text(
                        "Pane ${index + 1} is empty",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textTertiary
                    )
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp)
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val totalHeightPx = with(density) { maxHeight.toPx() }

        when (layoutMode) {
            WorkspaceLayoutMode.SINGLE, WorkspaceLayoutMode.FREEFORM -> paneOrPlaceholder(0, Modifier.fillMaxSize())

            WorkspaceLayoutMode.SPLIT_2_VERTICAL -> Column(Modifier.fillMaxSize()) {
                paneOrPlaceholder(0, Modifier.weight(ratios.primarySplit).fillMaxWidth())
                HorizontalSplitHandle(
                    onDragDeltaPx = { dy ->
                        onUpdateRatios(
                            ratios.copy(primarySplit = LayoutMath.applyDelta(ratios.primarySplit, dy, totalHeightPx)),
                            false
                        )
                    },
                    onDragEnd = { onUpdateRatios(ratios, true) }
                )
                paneOrPlaceholder(1, Modifier.weight(1f - ratios.primarySplit).fillMaxWidth())
            }

            WorkspaceLayoutMode.SPLIT_2_HORIZONTAL -> Row(Modifier.fillMaxSize()) {
                paneOrPlaceholder(0, Modifier.weight(ratios.primarySplit).fillMaxHeight())
                VerticalSplitHandle(
                    onDragDeltaPx = { dx ->
                        onUpdateRatios(
                            ratios.copy(primarySplit = LayoutMath.applyDelta(ratios.primarySplit, dx, totalWidthPx)),
                            false
                        )
                    },
                    onDragEnd = { onUpdateRatios(ratios, true) }
                )
                paneOrPlaceholder(1, Modifier.weight(1f - ratios.primarySplit).fillMaxHeight())
            }

            WorkspaceLayoutMode.SPLIT_3_TOP_WIDE -> Column(Modifier.fillMaxSize()) {
                paneOrPlaceholder(0, Modifier.weight(ratios.primarySplit).fillMaxWidth())
                HorizontalSplitHandle(
                    onDragDeltaPx = { dy ->
                        onUpdateRatios(
                            ratios.copy(primarySplit = LayoutMath.applyDelta(ratios.primarySplit, dy, totalHeightPx)),
                            false
                        )
                    },
                    onDragEnd = { onUpdateRatios(ratios, true) }
                )
                Row(Modifier.weight(1f - ratios.primarySplit).fillMaxWidth()) {
                    paneOrPlaceholder(1, Modifier.weight(ratios.secondarySplit).fillMaxHeight())
                    VerticalSplitHandle(
                        onDragDeltaPx = { dx ->
                            onUpdateRatios(
                                ratios.copy(secondarySplit = LayoutMath.applyDelta(ratios.secondarySplit, dx, totalWidthPx)),
                                false
                            )
                        },
                        onDragEnd = { onUpdateRatios(ratios, true) }
                    )
                    paneOrPlaceholder(2, Modifier.weight(1f - ratios.secondarySplit).fillMaxHeight())
                }
            }

            WorkspaceLayoutMode.SPLIT_3_LEFT_WIDE -> Row(Modifier.fillMaxSize()) {
                paneOrPlaceholder(0, Modifier.weight(ratios.primarySplit).fillMaxHeight())
                VerticalSplitHandle(
                    onDragDeltaPx = { dx ->
                        onUpdateRatios(
                            ratios.copy(primarySplit = LayoutMath.applyDelta(ratios.primarySplit, dx, totalWidthPx)),
                            false
                        )
                    },
                    onDragEnd = { onUpdateRatios(ratios, true) }
                )
                Column(Modifier.weight(1f - ratios.primarySplit).fillMaxHeight()) {
                    paneOrPlaceholder(1, Modifier.weight(ratios.secondarySplit).fillMaxWidth())
                    HorizontalSplitHandle(
                        onDragDeltaPx = { dy ->
                            onUpdateRatios(
                                ratios.copy(secondarySplit = LayoutMath.applyDelta(ratios.secondarySplit, dy, totalHeightPx)),
                                false
                            )
                        },
                        onDragEnd = { onUpdateRatios(ratios, true) }
                    )
                    paneOrPlaceholder(2, Modifier.weight(1f - ratios.secondarySplit).fillMaxWidth())
                }
            }

            WorkspaceLayoutMode.SPLIT_3_STACK -> Column(Modifier.fillMaxSize()) {
                val w0 = (ratios.primarySplit * 0.66f).coerceIn(0.2f, 0.55f)
                val w1 = ((1f - w0) * ratios.secondarySplit).coerceIn(0.2f, 0.55f)
                val w2 = (1f - w0 - w1).coerceAtLeast(0.18f)
                paneOrPlaceholder(0, Modifier.weight(w0).fillMaxWidth())
                HorizontalSplitHandle(
                    onDragDeltaPx = { dy ->
                        onUpdateRatios(
                            ratios.copy(primarySplit = LayoutMath.applyDelta(ratios.primarySplit, dy, totalHeightPx)),
                            false
                        )
                    },
                    onDragEnd = { onUpdateRatios(ratios, true) }
                )
                paneOrPlaceholder(1, Modifier.weight(w1).fillMaxWidth())
                HorizontalSplitHandle(
                    onDragDeltaPx = { dy ->
                        onUpdateRatios(
                            ratios.copy(secondarySplit = LayoutMath.applyDelta(ratios.secondarySplit, dy, totalHeightPx)),
                            false
                        )
                    },
                    onDragEnd = { onUpdateRatios(ratios, true) }
                )
                paneOrPlaceholder(2, Modifier.weight(w2).fillMaxWidth())
            }

            WorkspaceLayoutMode.GRID_4 -> Column(Modifier.fillMaxSize()) {
                Row(Modifier.weight(ratios.primarySplit).fillMaxWidth()) {
                    paneOrPlaceholder(0, Modifier.weight(ratios.secondarySplit).fillMaxHeight())
                    VerticalSplitHandle(
                        onDragDeltaPx = { dx ->
                            onUpdateRatios(
                                ratios.copy(secondarySplit = LayoutMath.applyDelta(ratios.secondarySplit, dx, totalWidthPx)),
                                false
                            )
                        },
                        onDragEnd = { onUpdateRatios(ratios, true) }
                    )
                    paneOrPlaceholder(1, Modifier.weight(1f - ratios.secondarySplit).fillMaxHeight())
                }
                HorizontalSplitHandle(
                    onDragDeltaPx = { dy ->
                        onUpdateRatios(
                            ratios.copy(primarySplit = LayoutMath.applyDelta(ratios.primarySplit, dy, totalHeightPx)),
                            false
                        )
                    },
                    onDragEnd = { onUpdateRatios(ratios, true) }
                )
                Row(Modifier.weight(1f - ratios.primarySplit).fillMaxWidth()) {
                    paneOrPlaceholder(2, Modifier.weight(ratios.tertiarySplit).fillMaxHeight())
                    VerticalSplitHandle(
                        onDragDeltaPx = { dx ->
                            onUpdateRatios(
                                ratios.copy(tertiarySplit = LayoutMath.applyDelta(ratios.tertiarySplit, dx, totalWidthPx)),
                                false
                            )
                        },
                        onDragEnd = { onUpdateRatios(ratios, true) }
                    )
                    paneOrPlaceholder(3, Modifier.weight(1f - ratios.tertiarySplit).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun HorizontalSplitHandle(
    onDragDeltaPx: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val palette = PrismTheme.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = onDragEnd,
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDeltaPx(dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(4.5.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(palette.dividerHandle)
        )
    }
}

@Composable
private fun VerticalSplitHandle(
    onDragDeltaPx: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val palette = PrismTheme.palette
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(16.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = onDragEnd,
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDeltaPx(dragAmount.x)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(4.5.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(palette.dividerHandle)
        )
    }
}

@Composable
private fun EmptyWorkspaceOnboarding(
    onQuickAdd: (PlatformSpec) -> Unit,
    onBrowseDirectory: () -> Unit
) {
    val palette = PrismTheme.palette
    val featured = remember { PlatformCatalog.builtInPlatforms.take(6) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Editorial masthead
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PrismLogoMark(size = 48.dp)
                StgBrandBadge()
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "MULTI-ACCOUNT INSTRUMENT",
                    style = com.universalworkspace.app.ui.theme.PrismType.sectionKicker,
                    color = palette.accent
                )
                Text(
                    text = "Independent sessions.\nSimultaneous control.",
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.textPrimary
                )
                Text(
                    text = "Operate multiple Claude, ChatGPT, Gemini, and custom web applications side-by-side inside isolated Chromium storage partitions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }

            // Crisp architectural spec strip (zero puffy rounded pills!)
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SpecCell("ISOLATION", "Per-window profile", Modifier.weight(1f))
                SpecCell("LAYOUTS", "Free · 2 · 3 · 2×2", Modifier.weight(1f))
                SpecCell("PERSIST", "On-device only", Modifier.weight(1f))
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))

            // Quick launch directory index
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "01 / QUICK LAUNCH",
                        style = com.universalworkspace.app.ui.theme.PrismType.sectionKicker,
                        color = palette.textTertiary
                    )
                    Text(
                        text = "TAP TO SPAWN",
                        style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                        color = palette.textTertiary
                    )
                }

                featured.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { platform ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel))
                                    .clickable { onQuickAdd(platform) },
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.border),
                                shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PlatformBadge(
                                        monogram = platform.monogram,
                                        accentColorHex = platform.accentColorHex,
                                        size = 34.dp,
                                        cornerRadius = com.universalworkspace.app.ui.theme.PrismRadius.control,
                                        platformId = platform.id
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = platform.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = platform.category.name,
                                            style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                                            color = palette.textTertiary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Button(
                onClick = onBrowseDirectory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                )
            ) {
                Icon(Icons.Rounded.Apps, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "OPEN FULL INDEX & CUSTOM URLS",
                    style = com.universalworkspace.app.ui.theme.PrismType.monoIndex,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SpecCell(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = PrismTheme.palette
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
            color = palette.textTertiary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
