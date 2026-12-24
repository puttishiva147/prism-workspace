package com.universalworkspace.app

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.browser.customtabs.CustomTabsIntent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.universalworkspace.app.data.AccountAssignmentMode
import com.universalworkspace.app.data.AppCategory
import com.universalworkspace.app.data.AppPreferences
import com.universalworkspace.app.data.DownloadRecordEntity
import com.universalworkspace.app.data.FreeformBoundsCodec
import com.universalworkspace.app.data.FreeformWindowBounds
import com.universalworkspace.app.data.GestureMode
import com.universalworkspace.app.data.MemoryBudgetMode
import com.universalworkspace.app.data.PlatformAccount
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.PlatformSpec
import com.universalworkspace.app.data.SplitLayoutRatios
import com.universalworkspace.app.data.ThemeMode
import com.universalworkspace.app.data.UrlUtils
import com.universalworkspace.app.data.UserAgentMode
import com.universalworkspace.app.data.WindowRuntimeInfo
import com.universalworkspace.app.data.WindowRuntimeStatus
import com.universalworkspace.app.data.WorkspaceLayoutMode
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.session.IsolationAuditResult
import com.universalworkspace.app.session.IsolationCapabilities
import com.universalworkspace.app.shortcuts.LauncherShortcutHelper
import com.universalworkspace.app.shortcuts.PinShortcutResult
import com.universalworkspace.app.webview.PoolMetrics
import com.universalworkspace.app.webview.WebPermissionPrompt
import com.universalworkspace.app.webview.WebPopupRequest
import com.universalworkspace.app.webview.WindowWebCallbacks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class AppDestination {
    HOME,
    WORKSPACE,
    MANAGER,
    MULTI_ACCOUNTS,
    DIRECTORY,
    SETTINGS,
    DOWNLOADS
}

data class PendingFileChooser(
    val windowId: String,
    val params: WebChromeClient.FileChooserParams,
    val callback: ValueCallback<Array<Uri>>
)

data class WorkspaceUiState(
    val destination: AppDestination = AppDestination.HOME,
    val windows: List<WorkspaceWindow> = emptyList(),
    val accounts: List<PlatformAccount> = emptyList(),
    val customPlatforms: List<PlatformSpec> = emptyList(),
    val downloads: List<DownloadRecordEntity> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val activeWindowId: String? = null,
    val splitWindowIds: List<String> = emptyList(),
    val ratios: SplitLayoutRatios = SplitLayoutRatios(),
    val freeformBounds: Map<String, FreeformWindowBounds> = emptyMap(),
    val runtimeMap: Map<String, WindowRuntimeInfo> = emptyMap(),
    val capabilities: IsolationCapabilities? = null,
    val poolMetrics: PoolMetrics? = null,
    val auditResult: IsolationAuditResult? = null,
    val headerCollapsed: Boolean = false,
    val maximizedPaneWindowId: String? = null,
    val initialized: Boolean = false
) {
    val allPlatforms: List<PlatformSpec>
        get() = PlatformCatalog.builtInPlatforms + customPlatforms

    val savedHomeWindows: List<WorkspaceWindow>
        get() = WorkspaceWindow.sortForHomeShortcuts(windows.filter { it.isSavedToHome })

    val openStageWindows: List<WorkspaceWindow>
        get() = windows.filter { it.isOpenInStage }

    val activeWindow: WorkspaceWindow?
        get() = openStageWindows.firstOrNull { it.id == activeWindowId }
            ?: openStageWindows.firstOrNull()
            ?: windows.firstOrNull { it.id == activeWindowId }

    val effectiveVisibleWindows: List<WorkspaceWindow>
        get() {
            val stage = openStageWindows
            if (stage.isEmpty()) return emptyList()
            maximizedPaneWindowId?.let { maxId ->
                stage.firstOrNull { it.id == maxId }?.let { return listOf(it) }
            }
            if (preferences.currentLayout == WorkspaceLayoutMode.FREEFORM) {
                return stage.filter { !(freeformBounds[it.id]?.isMinimized ?: false) }
            }
            val count = preferences.currentLayout.paneCount
            if (count <= 1) {
                return listOfNotNull(activeWindow?.takeIf { it.isOpenInStage } ?: stage.firstOrNull())
            }
            val chosen = splitWindowIds
                .mapNotNull { id -> stage.firstOrNull { it.id == id } }
                .distinctBy { it.id }
                .toMutableList()
            for (win in stage) {
                if (chosen.size >= count) break
                if (chosen.none { it.id == win.id }) {
                    chosen.add(win)
                }
            }
            return chosen.take(count)
        }
}

class WorkspaceViewModel(application: Application) : AndroidViewModel(application), WindowWebCallbacks {
    private val app = application as PrismApplication
    private val repository = app.repository
    private val prefsRepo = app.preferencesRepository
    val profileManager = app.profileManager
    val webViewPool = app.webViewPool

    private val _destination = MutableStateFlow(AppDestination.HOME)
    private var pendingShortcutWindowId: String? = null
    private val _activeWindowId = MutableStateFlow<String?>(null)
    private val _splitWindowIds = MutableStateFlow<List<String>>(emptyList())
    private val _ratios = MutableStateFlow(SplitLayoutRatios())
    private val _freeformBounds = MutableStateFlow<Map<String, FreeformWindowBounds>>(emptyMap())
    private val _runtimeMap = MutableStateFlow<Map<String, WindowRuntimeInfo>>(emptyMap())
    private val _capabilities = MutableStateFlow<IsolationCapabilities?>(null)
    private val _poolMetrics = MutableStateFlow<PoolMetrics?>(null)
    private val _auditResult = MutableStateFlow<IsolationAuditResult?>(null)
    private val _headerCollapsed = MutableStateFlow(false)
    private val _maximizedPaneWindowId = MutableStateFlow<String?>(null)
    private val _initialized = MutableStateFlow(false)

    private val _permissionPrompt = MutableStateFlow<WebPermissionPrompt?>(null)
    val permissionPrompt: StateFlow<WebPermissionPrompt?> = _permissionPrompt.asStateFlow()

    private val _popupRequest = MutableStateFlow<WebPopupRequest?>(null)
    val popupRequest: StateFlow<WebPopupRequest?> = _popupRequest.asStateFlow()

    private val _fileChooserRequest = MutableSharedFlow<PendingFileChooser>(extraBufferCapacity = 4)
    val fileChooserRequest = _fileChooserRequest.asSharedFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    private val latestPreferences = MutableStateFlow(AppPreferences())
    private val latestWindows = MutableStateFlow<List<WorkspaceWindow>>(emptyList())
    private val latestAccounts = MutableStateFlow<List<PlatformAccount>>(emptyList())

    private val coreDataFlow = combine(
        repository.windows,
        repository.accounts,
        repository.customPlatforms,
        repository.downloads,
        prefsRepo.preferences
    ) { windows, accounts, customPlatforms, downloads, prefs ->
        CoreData(windows, accounts, customPlatforms, downloads, prefs)
    }

    private val localUiFlow = combine(
        _destination,
        _activeWindowId,
        _splitWindowIds,
        _ratios,
        _runtimeMap
    ) { dest, activeId, splitIds, ratios, runtime ->
        LocalUi(dest, activeId, splitIds, ratios, runtime)
    }

    private val metaUiFlow = combine(
        _capabilities,
        _poolMetrics,
        _auditResult,
        _headerCollapsed,
        _maximizedPaneWindowId,
        _initialized
    ) { arr ->
        MetaUi(
            capabilities = arr[0] as IsolationCapabilities?,
            poolMetrics = arr[1] as PoolMetrics?,
            auditResult = arr[2] as IsolationAuditResult?,
            headerCollapsed = arr[3] as Boolean,
            maximizedPaneWindowId = arr[4] as String?,
            initialized = arr[5] as Boolean
        )
    }

    val uiState: StateFlow<WorkspaceUiState> = combine(
        coreDataFlow,
        localUiFlow,
        metaUiFlow,
        _freeformBounds
    ) { core, local, meta, freeform ->
        latestPreferences.value = core.prefs
        latestWindows.value = core.windows
        latestAccounts.value = core.accounts
        WorkspaceUiState(
            destination = local.dest,
            windows = core.windows,
            accounts = core.accounts,
            customPlatforms = core.customPlatforms,
            downloads = core.downloads,
            preferences = core.prefs,
            activeWindowId = local.activeId ?: core.windows.firstOrNull()?.id,
            splitWindowIds = local.splitIds,
            ratios = local.ratios,
            freeformBounds = freeform,
            runtimeMap = local.runtime,
            capabilities = meta.capabilities,
            poolMetrics = meta.poolMetrics,
            auditResult = meta.auditResult,
            headerCollapsed = meta.headerCollapsed,
            maximizedPaneWindowId = meta.maximizedPaneWindowId,
            initialized = meta.initialized
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WorkspaceUiState()
    )

    init {
        viewModelScope.launch {
            val prefs = prefsRepo.preferences.first()
            latestPreferences.value = prefs
            _ratios.value = SplitLayoutRatios(prefs.primaryRatio, prefs.secondaryRatio, prefs.tertiaryRatio).clamped()
            _freeformBounds.value = FreeformBoundsCodec.decode(prefs.freeformBoundsRaw)

            val existing = withContext(Dispatchers.IO) { repository.getAllWindows() }
            if (prefs.restoreWindowsOnLaunch) {
                _activeWindowId.value = prefs.activeWindowId?.takeIf { id -> existing.any { it.id == id } }
                    ?: existing.firstOrNull { it.isOpenInStage }?.id
                    ?: existing.firstOrNull()?.id
                _splitWindowIds.value = prefs.splitWindowIds.filter { id -> existing.any { it.id == id } }
            } else {
                // Respect user setting: reset layout while preserving all saved accounts & sessions.
                prefsRepo.setCurrentLayout(prefs.defaultLayout)
                _activeWindowId.value = existing.firstOrNull { it.isOpenInStage }?.id
                    ?: existing.firstOrNull()?.id
                _splitWindowIds.value = emptyList()
            }

            withContext(Dispatchers.Default) {
                LauncherShortcutHelper.syncDynamicShortcuts(app, existing)
            }

            val shortcutTarget = pendingShortcutWindowId
            pendingShortcutWindowId = null
            if (!shortcutTarget.isNullOrBlank() && existing.any { it.id == shortcutTarget }) {
                openFromShortcut(shortcutTarget)
            } else if (prefs.openHomeOnLaunch && existing.isNotEmpty()) {
                _destination.value = AppDestination.HOME
            } else {
                _destination.value = AppDestination.WORKSPACE
            }

            refreshCapabilitiesAndMetrics()
            _initialized.value = true
        }
    }

    fun handleShortcutLaunch(windowId: String?) {
        if (windowId.isNullOrBlank()) return
        if (!_initialized.value) {
            pendingShortcutWindowId = windowId
            return
        }
        openFromShortcut(windowId)
    }

    fun openFromShortcut(windowId: String) {
        viewModelScope.launch {
            val target = latestWindows.value.firstOrNull { it.id == windowId }
                ?: withContext(Dispatchers.IO) { repository.getAllWindows().firstOrNull { it.id == windowId } }
            if (target == null) {
                _toastMessage.tryEmit("That saved account shortcut is no longer available.")
                _destination.value = AppDestination.HOME
                return@launch
            }
            restoreWindowFromHome(target)
        }
    }

    fun navigateTo(destination: AppDestination) {
        _destination.value = destination
        if (destination == AppDestination.SETTINGS || destination == AppDestination.MANAGER || destination == AppDestination.HOME) {
            refreshCapabilitiesAndMetrics()
        }
    }

    fun toggleHeaderCollapsed() {
        _headerCollapsed.update { !it }
    }

    fun refreshCapabilitiesAndMetrics() {
        viewModelScope.launch(Dispatchers.Main) {
            _capabilities.value = runCatching { profileManager.getCapabilities() }.getOrNull()
            _poolMetrics.value = runCatching { webViewPool.metrics(latestWindows.value.size) }.getOrNull()
            updateRuntimeStatusesFromPool()
        }
    }

    private fun updateRuntimeStatusesFromPool() {
        val visibleIds = uiState.value.effectiveVisibleWindows.map { it.id }.toSet()
        webViewPool.updateVisibleWindows(visibleIds)
        _runtimeMap.update { current ->
            val updated = current.toMutableMap()
            for (win in latestWindows.value) {
                val prev = updated[win.id] ?: WindowRuntimeInfo()
                val newStatus = when {
                    prev.lastError != null || prev.isRendererCrashed -> WindowRuntimeStatus.ERROR
                    win.id in visibleIds -> WindowRuntimeStatus.VISIBLE
                    webViewPool.isLive(win.id) -> WindowRuntimeStatus.LIVE
                    else -> if (prev.status == WindowRuntimeStatus.IDLE) WindowRuntimeStatus.IDLE else WindowRuntimeStatus.SLEEPING
                }
                updated[win.id] = prev.copy(status = newStatus)
            }
            updated
        }
    }

    fun obtainWebView(window: WorkspaceWindow, darkModePreferred: Boolean): WebView {
        val prefs = latestPreferences.value
        val wv = webViewPool.getOrCreate(
            window = window,
            callbacks = this,
            restoreNavigationState = prefs.restoreNavigationState,
            allowThirdPartyCookies = prefs.thirdPartyCookiesPerProfile,
            safeBrowsingEnabled = prefs.safeBrowsingEnabled,
            darkModePreferred = darkModePreferred
        )
        webViewPool.updateVisibleWindows(uiState.value.effectiveVisibleWindows.map { it.id }.toSet())
        webViewPool.enforceBudget(prefs.memoryBudgetMode, prefs.restoreNavigationState)
        _poolMetrics.value = webViewPool.metrics(latestWindows.value.size)
        updateRuntimeStatusesFromPool()
        return wv
    }

    fun createWindow(
        platform: PlatformSpec,
        accountLabel: String,
        customTitle: String? = null,
        accentColorHex: Long = platform.accentColorHex,
        userAgentMode: UserAgentMode = UserAgentMode.DEFAULT,
        openImmediately: Boolean = true
    ) {
        viewModelScope.launch {
            val created = withContext(Dispatchers.IO) {
                repository.createWindow(
                    platform = platform,
                    accountLabel = accountLabel,
                    customTitle = customTitle,
                    accentColorHex = accentColorHex,
                    userAgentMode = userAgentMode
                )
            }
            withContext(Dispatchers.Default) {
                val updated = withContext(Dispatchers.IO) { repository.getAllWindows() }
                LauncherShortcutHelper.syncDynamicShortcuts(app, updated)
            }
            if (openImmediately) {
                selectWindow(created.id)
                _destination.value = AppDestination.WORKSPACE
            }
            _toastMessage.tryEmit("Created & saved isolated shortcut: ${created.shortcutDisplayName}")
            refreshCapabilitiesAndMetrics()
        }
    }

    fun duplicateWindowIsolated(source: WorkspaceWindow) {
        viewModelScope.launch {
            val clone = withContext(Dispatchers.IO) {
                repository.duplicateWindowIsolated(source)
            }
            withContext(Dispatchers.Default) {
                val updated = withContext(Dispatchers.IO) { repository.getAllWindows() }
                LauncherShortcutHelper.syncDynamicShortcuts(app, updated)
            }
            selectWindow(clone.id)
            _toastMessage.tryEmit("Duplicated as new isolated session (${clone.shortProfileTag})")
            refreshCapabilitiesAndMetrics()
        }
    }

    fun selectWindow(windowId: String) {
        _activeWindowId.value = windowId
        _maximizedPaneWindowId.value = null
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setActiveWindowId(windowId)
            repository.touchLastActive(windowId)
        }
        viewModelScope.launch(Dispatchers.Main) {
            updateRuntimeStatusesFromPool()
        }
    }

    fun openWindowFromManager(windowId: String) {
        val window = latestWindows.value.firstOrNull { it.id == windowId }
        if (window != null) {
            restoreWindowFromHome(window)
        } else {
            selectWindow(windowId)
            _destination.value = AppDestination.WORKSPACE
        }
    }

    /**
     * One-tap restore from Home Shortcuts or Android launcher shortcut:
     * marks the window open in Stage (without altering cookies/profile) and displays it live.
     */
    fun restoreWindowFromHome(window: WorkspaceWindow) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.restoreWindowFromHome(window.id)
            }
            val currentLayout = latestPreferences.value.currentLayout
            if (currentLayout.paneCount > 1) {
                val existing = _splitWindowIds.value.toMutableList()
                if (window.id !in existing) {
                    if (existing.size >= currentLayout.paneCount) {
                        existing[0] = window.id
                    } else {
                        existing.add(0, window.id)
                    }
                    setSplitWindows(existing)
                }
            }
            selectWindow(window.id)
            _destination.value = AppDestination.WORKSPACE
        }
    }

    /**
     * Safely parks a window back to the Home Shortcuts screen:
     * flushes cookies, saves navigation snapshot, sleeps WebView, and hides it from Stage
     * while KEEPING its isolated Chromium profile, cookies, and shortcut card intact.
     */
    fun parkWindowToHome(window: WorkspaceWindow) {
        viewModelScope.launch(Dispatchers.Main) {
            profileManager.flushProfileCookies(window.profileName)
            webViewPool.saveAndSleepWindow(window.id, latestPreferences.value.restoreNavigationState)
            withContext(Dispatchers.IO) {
                repository.parkWindowToHome(window.id)
            }
            if (_maximizedPaneWindowId.value == window.id) {
                _maximizedPaneWindowId.value = null
            }
            val remainingOpen = latestWindows.value.filter { it.id != window.id && it.isOpenInStage }
            if (_activeWindowId.value == window.id) {
                _activeWindowId.value = remainingOpen.firstOrNull()?.id
                prefsRepo.setActiveWindowId(_activeWindowId.value)
            }
            setSplitWindows(_splitWindowIds.value.filter { it != window.id })
            if (remainingOpen.isEmpty() && _destination.value == AppDestination.WORKSPACE) {
                _destination.value = AppDestination.HOME
            }
            _toastMessage.tryEmit("Saved ${window.shortcutDisplayName} to Home. Login session preserved.")
            refreshCapabilitiesAndMetrics()
        }
    }

    fun pinShortcutToPhoneHome(context: Context, window: WorkspaceWindow) {
        val monogram = PlatformCatalog.findById(window.platformId, uiState.value.customPlatforms)?.monogram
            ?: PlatformCatalog.monogramForName(window.title)
        when (LauncherShortcutHelper.requestPinAccountShortcut(context, window, monogram)) {
            PinShortcutResult.REQUESTED ->
                _toastMessage.tryEmit("Shortcut prompt sent for ${window.shortcutDisplayName}")
            PinShortcutResult.UNSUPPORTED ->
                _toastMessage.tryEmit("Your launcher doesn't support pinned shortcuts. Access saved accounts inside Prism Home.")
            PinShortcutResult.FAILED ->
                _toastMessage.tryEmit("Could not pin shortcut right now.")
        }
    }

    fun assignWindowToPane(paneIndex: Int, windowId: String) {
        val count = latestPreferences.value.currentLayout.paneCount
        val current = uiState.value.effectiveVisibleWindows.map { it.id }.toMutableList()
        val stageWindows = latestWindows.value.filter { it.isOpenInStage }
        while (current.size < count) {
            val next = stageWindows.firstOrNull { it.id !in current }?.id ?: break
            current.add(next)
        }
        if (paneIndex in current.indices) {
            val existingIdx = current.indexOf(windowId)
            if (existingIdx >= 0 && existingIdx != paneIndex) {
                // Swap panes so both remain interactive with zero duplicate WebView parenting!
                val temp = current[paneIndex]
                current[paneIndex] = windowId
                current[existingIdx] = temp
            } else {
                current[paneIndex] = windowId
            }
            setSplitWindows(current)
            selectWindow(windowId)
        }
    }

    private fun setSplitWindows(ids: List<String>) {
        val distinct = ids.distinct()
        _splitWindowIds.value = distinct
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setSplitWindowIds(distinct)
        }
    }

    fun setLayoutMode(mode: WorkspaceLayoutMode) {
        _maximizedPaneWindowId.value = null
        val currentWindows = latestWindows.value.filter { it.isOpenInStage }
        val desired = _splitWindowIds.value.filter { id -> currentWindows.any { it.id == id } }.toMutableList()
        _activeWindowId.value?.let { activeId ->
            if (activeId !in desired && currentWindows.any { it.id == activeId }) {
                desired.add(0, activeId)
            }
        }
        for (w in currentWindows) {
            if (desired.size >= mode.paneCount) break
            if (w.id !in desired) desired.add(w.id)
        }
        _splitWindowIds.value = desired
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setCurrentLayout(mode)
            prefsRepo.setSplitWindowIds(desired)
        }
        viewModelScope.launch(Dispatchers.Main) {
            updateRuntimeStatusesFromPool()
        }
    }

    fun toggleMaximizePane(windowId: String) {
        _maximizedPaneWindowId.update { current ->
            if (current == windowId) null else windowId
        }
        viewModelScope.launch(Dispatchers.Main) {
            updateRuntimeStatusesFromPool()
        }
    }

    fun updateSplitRatios(newRatios: SplitLayoutRatios, persist: Boolean = false) {
        val clamped = newRatios.clamped()
        _ratios.value = clamped
        if (persist) {
            viewModelScope.launch(Dispatchers.IO) {
                prefsRepo.setSplitRatios(clamped)
            }
        }
    }

    fun bringFreeformToFront(windowId: String) {
        val map = _freeformBounds.value.toMutableMap()
        val windows = latestWindows.value
        val maxZ = windows.mapIndexed { idx, w ->
            (map[w.id] ?: FreeformWindowBounds.cascadedForIndex(idx)).zIndex
        }.maxOrNull() ?: 0
        val idx = windows.indexOfFirst { it.id == windowId }.coerceAtLeast(0)
        val current = map[windowId] ?: FreeformWindowBounds.cascadedForIndex(idx)
        if (current.zIndex <= maxZ) {
            map[windowId] = current.copy(zIndex = maxZ + 1, isMinimized = false).clamped()
            _freeformBounds.value = map
        }
        if (_activeWindowId.value != windowId) {
            selectWindow(windowId)
        }
    }

    fun moveFreeformWindow(windowId: String, dx: Float, dy: Float) {
        val map = _freeformBounds.value.toMutableMap()
        val idx = latestWindows.value.indexOfFirst { it.id == windowId }.coerceAtLeast(0)
        val current = map[windowId] ?: FreeformWindowBounds.cascadedForIndex(idx)
        map[windowId] = current.copy(x = current.x + dx, y = current.y + dy).clamped()
        _freeformBounds.value = map
    }

    fun resizeFreeformWindow(windowId: String, dw: Float, dh: Float) {
        val map = _freeformBounds.value.toMutableMap()
        val idx = latestWindows.value.indexOfFirst { it.id == windowId }.coerceAtLeast(0)
        val current = map[windowId] ?: FreeformWindowBounds.cascadedForIndex(idx)
        map[windowId] = current.copy(width = current.width + dw, height = current.height + dh).clamped()
        _freeformBounds.value = map
    }

    fun snapFreeformWindow(windowId: String, target: FreeformWindowBounds) {
        val map = _freeformBounds.value.toMutableMap()
        map[windowId] = target.clamped()
        _freeformBounds.value = map
        persistFreeformBounds()
        bringFreeformToFront(windowId)
    }

    fun toggleMinimizeFreeform(windowId: String) {
        val map = _freeformBounds.value.toMutableMap()
        val idx = latestWindows.value.indexOfFirst { it.id == windowId }.coerceAtLeast(0)
        val current = map[windowId] ?: FreeformWindowBounds.cascadedForIndex(idx)
        map[windowId] = current.copy(isMinimized = !current.isMinimized)
        _freeformBounds.value = map
        persistFreeformBounds()
        viewModelScope.launch(Dispatchers.Main) { updateRuntimeStatusesFromPool() }
    }

    fun arrangeFreeformCascade() {
        val map = LinkedHashMap<String, FreeformWindowBounds>()
        latestWindows.value.forEachIndexed { idx, win ->
            map[win.id] = FreeformWindowBounds.cascadedForIndex(idx)
        }
        _freeformBounds.value = map
        persistFreeformBounds()
    }

    fun arrangeFreeformTiled() {
        val wins = latestWindows.value
        if (wins.isEmpty()) return
        val cols = if (wins.size <= 1) 1 else 2
        val rows = ((wins.size + cols - 1) / cols).coerceAtLeast(1)
        val cellW = (1f / cols)
        val cellH = (1f / rows)
        val pad = 0.012f
        val map = LinkedHashMap<String, FreeformWindowBounds>()
        wins.forEachIndexed { idx, win ->
            val col = idx % cols
            val row = idx / cols
            map[win.id] = FreeformWindowBounds(
                x = col * cellW + pad,
                y = row * cellH + pad,
                width = (cellW - pad * 2f).coerceAtLeast(FreeformWindowBounds.MIN_WIDTH),
                height = (cellH - pad * 2f).coerceAtLeast(FreeformWindowBounds.MIN_HEIGHT),
                zIndex = idx,
                isMinimized = false
            ).clamped()
        }
        _freeformBounds.value = map
        persistFreeformBounds()
    }

    fun persistFreeformBounds() {
        val raw = FreeformBoundsCodec.encode(_freeformBounds.value)
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setFreeformBoundsRaw(raw)
        }
    }

    fun renameWindow(windowId: String, newTitle: String, newAccountLabel: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameWindow(windowId, newTitle, newAccountLabel)
        }
    }

    fun togglePin(window: WorkspaceWindow) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setPinned(window.id, !window.isPinned)
        }
    }

    fun setWindowUserAgentMode(windowId: String, mode: UserAgentMode) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setUserAgentMode(windowId, mode)
        }
        viewModelScope.launch(Dispatchers.Main) {
            webViewPool.applyUserAgentMode(windowId, mode, reload = true)
            _toastMessage.tryEmit("Switched layout mode to ${mode.label}")
        }
    }

    // region Multi-Account Workspace Actions (optional & separate from Normal Windows)
    fun createPlatformAccount(platformId: String, accountName: String) {
        viewModelScope.launch {
            val created = withContext(Dispatchers.IO) {
                repository.createAccount(platformId, accountName)
            }
            _toastMessage.tryEmit("Created isolated account: ${created.accountName} (P·${created.shortProfileTag})")
            refreshCapabilitiesAndMetrics()
        }
    }

    fun renamePlatformAccount(accountId: String, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameAccount(accountId, newName)
        }
    }

    fun clearSingleAccountData(account: PlatformAccount) {
        viewModelScope.launch(Dispatchers.Main) {
            webViewPool.clearLiveViewsForProfile(account.profileName)
            val cleared = profileManager.clearSingleProfileData(account.profileName)
            withContext(Dispatchers.IO) {
                repository.setAccountHasSession(account.id, false)
            }
            _toastMessage.tryEmit(
                if (cleared) "Cleared session data ONLY for ${account.accountName}. All other accounts remain logged in."
                else "Multi-profile clearing unavailable on this System WebView."
            )
            refreshCapabilitiesAndMetrics()
        }
    }

    fun deletePlatformAccount(account: PlatformAccount) {
        viewModelScope.launch(Dispatchers.Main) {
            webViewPool.destroyProfileViews(account.profileName, deleteSavedState = true)
            profileManager.clearSingleProfileData(account.profileName)
            val remainingWindows = withContext(Dispatchers.IO) {
                // Close any Multi-Account windows assigned strictly to this deleted account;
                // Normal Windows are NEVER touched!
                val affected = repository.getAllWindows().filter {
                    it.isMultiAccountWindow && it.assignedAccountId == account.id
                }
                affected.forEach { repository.deleteWindow(it.id) }
                repository.deleteAccount(account.id)
                repository.enqueueProfileDeletion(account.profileName)
                repository.getAllWindows()
            }
            withContext(Dispatchers.Default) {
                LauncherShortcutHelper.syncDynamicShortcuts(app, remainingWindows)
            }
            _toastMessage.tryEmit("Deleted account ${account.accountName} & wiped its isolated profile.")
            refreshCapabilitiesAndMetrics()
        }
    }

    fun createMultiAccountWindow(
        platform: PlatformSpec,
        existingAccount: PlatformAccount?,
        newAccountName: String?,
        assignmentMode: AccountAssignmentMode,
        customTitle: String? = null,
        userAgentMode: UserAgentMode = UserAgentMode.DEFAULT
    ) {
        viewModelScope.launch {
            val account = existingAccount ?: withContext(Dispatchers.IO) {
                repository.createAccount(
                    platformId = platform.id,
                    accountName = newAccountName ?: "Account 1"
                )
            }
            val created = withContext(Dispatchers.IO) {
                repository.createMultiAccountWindow(
                    platform = platform,
                    account = account,
                    assignmentMode = assignmentMode,
                    customTitle = customTitle,
                    userAgentMode = userAgentMode
                )
            }
            withContext(Dispatchers.Default) {
                val updated = withContext(Dispatchers.IO) { repository.getAllWindows() }
                LauncherShortcutHelper.syncDynamicShortcuts(app, updated)
            }
            selectWindow(created.id)
            _destination.value = AppDestination.WORKSPACE
            _toastMessage.tryEmit(
                "Opened ${created.title} (${assignmentMode.shortLabel}) with ${account.accountName}"
            )
            refreshCapabilitiesAndMetrics()
        }
    }

    /**
     * Switches a FLEXIBLE Multi-Account Window to a different isolated [targetAccount]
     * WITHOUT logging out any account or sharing cookies. Saves the outgoing account's
     * state snapshot & flushes cookies first so switching back is instant.
     */
    fun switchWindowAccount(window: WorkspaceWindow, targetAccount: PlatformAccount) {
        if (!window.isMultiAccountWindow) return
        if (window.isLocked) {
            _toastMessage.tryEmit("Unlock this window first to switch accounts.")
            return
        }
        if (window.accountAssignmentMode == AccountAssignmentMode.FIXED) {
            _toastMessage.tryEmit("Fixed Mode window. Change to Flexible Mode to switch accounts.")
            return
        }
        if (window.assignedAccountId == targetAccount.id) return

        viewModelScope.launch(Dispatchers.Main) {
            // Save outgoing navigation snapshot & commit outgoing account cookies to disk.
            webViewPool.saveStateForWindow(window)
            profileManager.flushProfileCookies(window.profileName)

            val platformUrl = PlatformCatalog.findById(window.platformId, uiState.value.customPlatforms)?.url
                ?: window.initialUrl
            withContext(Dispatchers.IO) {
                repository.assignAccountToWindow(window.id, targetAccount, platformUrl)
            }
            _toastMessage.tryEmit("Switched ${window.title} → ${targetAccount.accountName}")
            refreshCapabilitiesAndMetrics()
        }
    }

    fun createAccountAndSwitch(window: WorkspaceWindow, newAccountName: String) {
        if (!window.isMultiAccountWindow || window.isLocked || window.accountAssignmentMode == AccountAssignmentMode.FIXED) {
            return
        }
        viewModelScope.launch {
            val acct = withContext(Dispatchers.IO) {
                repository.createAccount(window.platformId, newAccountName)
            }
            switchWindowAccount(window, acct)
        }
    }

    fun setWindowAssignmentMode(window: WorkspaceWindow, mode: AccountAssignmentMode) {
        if (!window.isMultiAccountWindow) return
        if (window.isLocked) {
            _toastMessage.tryEmit("Unlock this window first to change assignment mode.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.setAssignmentMode(window.id, mode)
        }
        _toastMessage.tryEmit("${window.title} set to ${mode.label}")
    }

    fun toggleWindowLocked(window: WorkspaceWindow) {
        val next = !window.isLocked
        viewModelScope.launch(Dispatchers.IO) {
            repository.setLocked(window.id, next)
        }
        _toastMessage.tryEmit(if (next) "Locked ${window.displayLabel}" else "Unlocked ${window.displayLabel}")
    }
    // endregion

    fun moveWindow(windowId: String, direction: Int) {
        val list = latestWindows.value.toMutableList()
        val index = list.indexOfFirst { it.id == windowId }
        if (index < 0) return
        if (list[index].isLocked) {
            _toastMessage.tryEmit("Unlock this window to move it.")
            return
        }
        val target = (index + direction).coerceIn(0, list.lastIndex)
        if (target == index) return
        val item = list.removeAt(index)
        list.add(target, item)
        viewModelScope.launch(Dispatchers.IO) {
            repository.persistOrder(list)
        }
    }

    fun reorderWindows(fromIndex: Int, toIndex: Int) {
        val list = latestWindows.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        if (list[fromIndex].isLocked) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        viewModelScope.launch(Dispatchers.IO) {
            repository.persistOrder(list)
        }
    }

    fun swipeRelativeWindow(delta: Int) {
        val list = latestWindows.value.filter { it.isOpenInStage }
        if (list.size < 2) return
        val currentIdx = list.indexOfFirst { it.id == _activeWindowId.value }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).coerceIn(0, list.lastIndex)
        if (nextIdx != currentIdx) {
            selectWindow(list[nextIdx].id)
        }
    }

    fun reloadWindow(windowId: String) {
        _runtimeMap.update { map ->
            map + (windowId to (map[windowId] ?: WindowRuntimeInfo()).copy(
                lastError = null,
                isAuthRestrictionLikely = false,
                isRendererCrashed = false,
                isLoading = true
            ))
        }
        viewModelScope.launch(Dispatchers.Main) {
            val win = latestWindows.value.firstOrNull { it.id == windowId }
            val wv = if (win != null) webViewPool.getLiveWebViewForWindow(win) else webViewPool.getLiveWebView(windowId)
            if (wv != null) {
                wv.reload()
            } else if (win != null) {
                obtainWebView(win, isDarkThemeEffective())
            }
        }
    }

    fun goBack(windowId: String): Boolean {
        val win = latestWindows.value.firstOrNull { it.id == windowId }
        val wv = (if (win != null) webViewPool.getLiveWebViewForWindow(win) else webViewPool.getLiveWebView(windowId))
            ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForward(windowId: String) {
        val win = latestWindows.value.firstOrNull { it.id == windowId }
        val wv = if (win != null) webViewPool.getLiveWebViewForWindow(win) else webViewPool.getLiveWebView(windowId)
        wv?.takeIf { it.canGoForward() }?.goForward()
    }

    fun goHome(window: WorkspaceWindow) {
        viewModelScope.launch(Dispatchers.Main) {
            webViewPool.getLiveWebViewForWindow(window)?.loadUrl(window.initialUrl)
        }
    }

    fun recoverCrashedWindow(window: WorkspaceWindow, darkModePreferred: Boolean) {
        _runtimeMap.update { map ->
            map + (window.id to WindowRuntimeInfo(status = WindowRuntimeStatus.VISIBLE, isLoading = true))
        }
        viewModelScope.launch(Dispatchers.Main) {
            val prefs = latestPreferences.value
            webViewPool.recreateAfterRendererCrash(
                window = window,
                callbacks = this@WorkspaceViewModel,
                allowThirdPartyCookies = prefs.thirdPartyCookiesPerProfile,
                safeBrowsingEnabled = prefs.safeBrowsingEnabled,
                darkModePreferred = darkModePreferred
            )
            refreshCapabilitiesAndMetrics()
        }
    }

    /**
     * Clears cookies, cache, localStorage, IndexedDB, and service-worker data STRICTLY
     * for [window]'s isolated profile. All other accounts stay logged in.
     */
    fun clearSingleWindowData(window: WorkspaceWindow, reloadAfter: Boolean = true) {
        viewModelScope.launch(Dispatchers.Main) {
            webViewPool.clearLiveViewHistoryAndCache(window.id)
            val cleared = profileManager.clearSingleProfileData(window.profileName)
            withContext(Dispatchers.IO) {
                repository.setHasSession(window.id, false)
                if (window.isMultiAccountWindow && !window.assignedAccountId.isNullOrBlank()) {
                    repository.setAccountHasSession(window.assignedAccountId, false)
                }
            }
            _runtimeMap.update { map ->
                map + (window.id to WindowRuntimeInfo(status = WindowRuntimeStatus.VISIBLE))
            }
            if (reloadAfter) {
                webViewPool.getLiveWebViewForWindow(window)?.loadUrl(window.initialUrl)
            }
            _toastMessage.tryEmit(
                if (cleared) "Cleared isolated data for ${window.displayLabel}. Other accounts remain intact."
                else "Multi-profile clearing unavailable on this System WebView."
            )
            refreshCapabilitiesAndMetrics()
        }
    }

    fun closeWindow(window: WorkspaceWindow, wipeSessionData: Boolean) {
        if (window.isLocked) {
            _toastMessage.tryEmit("Unlock ${window.displayLabel} first to remove it.")
            return
        }
        viewModelScope.launch(Dispatchers.Main) {
            // For Multi-Account Windows, closing a window NEVER deletes the underlying PlatformAccount
            // or its login cookies so other windows / future windows stay signed in!
            val shouldWipeProfile = wipeSessionData && !window.isMultiAccountWindow
            webViewPool.destroyWindow(window.id, deleteSavedState = true)
            if (shouldWipeProfile) {
                // Phase 1: wipe cookies/storage immediately in this Normal Window's isolated profile.
                profileManager.clearSingleProfileData(window.profileName)
            }
            val remainingAll = withContext(Dispatchers.IO) {
                repository.deleteWindow(window.id)
                if (shouldWipeProfile) {
                    // Phase 2: queue Chromium profile directory deletion for next cold start.
                    repository.enqueueProfileDeletion(window.profileName)
                }
                repository.getAllWindows()
            }
            withContext(Dispatchers.Default) {
                LauncherShortcutHelper.removeDynamicShortcut(app, window.id)
                LauncherShortcutHelper.syncDynamicShortcuts(app, remainingAll)
            }
            val remainingOpen = remainingAll.filter { it.isOpenInStage }
            if (_activeWindowId.value == window.id) {
                _activeWindowId.value = remainingOpen.firstOrNull()?.id ?: remainingAll.firstOrNull()?.id
                prefsRepo.setActiveWindowId(_activeWindowId.value)
            }
            if (_maximizedPaneWindowId.value == window.id) {
                _maximizedPaneWindowId.value = null
            }
            setSplitWindows(_splitWindowIds.value.filter { it != window.id })
            _runtimeMap.update { it - window.id }
            if (remainingAll.isEmpty() || (remainingOpen.isEmpty() && _destination.value == AppDestination.WORKSPACE)) {
                _destination.value = AppDestination.HOME
            }
            _toastMessage.tryEmit(
                when {
                    window.isMultiAccountWindow -> "Removed window ${window.title}. Account remains saved & signed in."
                    shouldWipeProfile -> "Removed ${window.shortcutDisplayName} & wiped session data"
                    else -> "Removed ${window.shortcutDisplayName}"
                }
            )
            refreshCapabilitiesAndMetrics()
        }
    }

    fun sleepHiddenWindowsNow() {
        viewModelScope.launch(Dispatchers.Main) {
            profileManager.flushAllProfileCookies(latestWindows.value)
            latestAccounts.value.map { it.profileName }.distinct().forEach {
                profileManager.flushProfileCookies(it)
            }
            val evicted = webViewPool.sleepAllHidden(latestPreferences.value.restoreNavigationState)
            _toastMessage.tryEmit("Saved & slept ${evicted.size} background window(s). Sessions remain logged in.")
            refreshCapabilitiesAndMetrics()
        }
    }

    fun runIsolationAudit() {
        viewModelScope.launch(Dispatchers.Main) {
            val result = profileManager.runIsolationAudit(latestWindows.value, latestAccounts.value)
            _auditResult.value = result
            refreshCapabilitiesAndMetrics()
        }
    }

    fun saveCustomPlatform(name: String, url: String, category: AppCategory, accentColorHex: Long, launchNow: Boolean) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                repository.saveCustomPlatform(name, url, category, accentColorHex)
            }
            if (saved == null) {
                _toastMessage.tryEmit("Enter a valid HTTPS website address (e.g., app.example.com).")
                return@launch
            }
            _toastMessage.tryEmit("Added ${saved.name} to directory")
            if (launchNow) {
                createWindow(saved, accountLabel = "Account 1")
            }
        }
    }

    fun deleteCustomPlatform(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCustomPlatform(id)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setThemeMode(mode) }
        val dark = mode == ThemeMode.DARK
        viewModelScope.launch(Dispatchers.Main) { webViewPool.applyDarkModeToAll(dark) }
    }

    fun setDefaultLayout(mode: WorkspaceLayoutMode) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setDefaultLayout(mode) }
    }

    fun setGestureMode(mode: GestureMode) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setGestureMode(mode) }
    }

    fun setRestoreWindows(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setRestoreWindows(enabled) }
    }

    fun setOpenHomeOnLaunch(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setOpenHomeOnLaunch(enabled) }
    }

    fun setRestoreNavigationState(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setRestoreNavigationState(enabled) }
    }

    fun setMemoryBudgetMode(mode: MemoryBudgetMode) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setMemoryBudgetMode(mode) }
        viewModelScope.launch(Dispatchers.Main) {
            webViewPool.enforceBudget(mode, latestPreferences.value.restoreNavigationState)
            refreshCapabilitiesAndMetrics()
        }
    }

    fun setSafeBrowsing(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setSafeBrowsing(enabled) }
    }

    fun setThirdPartyCookiesPerProfile(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setThirdPartyCookiesPerProfile(enabled) }
        viewModelScope.launch(Dispatchers.Main) { webViewPool.applyThirdPartyCookiesToAll(enabled) }
    }

    fun setShowWindowIndicatorStrip(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setShowWindowIndicatorStrip(enabled) }
    }

    fun setCompactPaneHeaders(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setCompactPaneHeaders(enabled) }
    }

    fun setAutoSleepOnLowMemory(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.setAutoSleepOnLowMemory(enabled) }
    }

    fun acceptPrivacyNotice() {
        viewModelScope.launch(Dispatchers.IO) { prefsRepo.acceptPrivacyNotice() }
    }

    fun deleteDownloadRecord(id: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteDownloadRecord(id) }
    }

    fun clearDownloadRecords() {
        viewModelScope.launch(Dispatchers.IO) { repository.clearDownloadRecords() }
    }

    fun openInCustomTab(context: Context, url: String) {
        runCatching {
            val uri = Uri.parse(url)
            val scheme = uri.scheme?.lowercase().orEmpty()
            if (scheme != "https" && scheme != "http") return
            val customTabs = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabs.launchUrl(context, uri)
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
        }
    }

    fun dismissPermissionPrompt() {
        _permissionPrompt.value = null
    }

    fun dismissPopupRequest() {
        _popupRequest.value = null
    }

    fun onHostPause() {
        // Persist every isolated cookie jar to disk BEFORE Android may pause/kill the process.
        // Never deletes windows or signs out accounts!
        profileManager.flushAllProfileCookies(latestWindows.value)
        latestAccounts.value.map { it.profileName }.distinct().forEach {
            profileManager.flushProfileCookies(it)
        }
        webViewPool.pauseAll()
    }

    fun onHostResume() {
        webViewPool.resumeVisible()
        refreshCapabilitiesAndMetrics()
    }

    private fun isDarkThemeEffective(): Boolean {
        return latestPreferences.value.themeMode != ThemeMode.LIGHT
    }

    // region WindowWebCallbacks
    override fun onProgressChanged(windowId: String, progress: Int) {
        _runtimeMap.update { map ->
            val prev = map[windowId] ?: WindowRuntimeInfo()
            map + (windowId to prev.copy(progress = progress, isLoading = progress in 1..99))
        }
    }

    override fun onTitleChanged(windowId: String, title: String) {
        _runtimeMap.update { map ->
            val prev = map[windowId] ?: WindowRuntimeInfo()
            map + (windowId to prev.copy(pageTitle = title))
        }
    }

    override fun onPageStarted(windowId: String, url: String) {
        _runtimeMap.update { map ->
            val prev = map[windowId] ?: WindowRuntimeInfo()
            map + (windowId to prev.copy(
                isLoading = true,
                lastError = null,
                isAuthRestrictionLikely = false,
                isRendererCrashed = false
            ))
        }
    }

    override fun onPageFinished(windowId: String, url: String, canGoBack: Boolean, canGoForward: Boolean) {
        _runtimeMap.update { map ->
            val prev = map[windowId] ?: WindowRuntimeInfo()
            map + (windowId to prev.copy(
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward
            ))
        }
        val window = latestWindows.value.firstOrNull { it.id == windowId }
        if (window != null) {
            // Immediately commit session cookies to disk (never logs or inspects cookie values).
            profileManager.flushProfileCookies(window.profileName)
            val hasCookies = url.startsWith("https://") &&
                profileManager.hasStoredCookies(window.profileName, url)
            if (hasCookies && (!window.hasSession || !window.isSavedToHome)) {
                viewModelScope.launch(Dispatchers.IO) {
                    repository.setHasSession(windowId, true)
                    repository.setSavedToHome(windowId, true)
                    if (window.isMultiAccountWindow && !window.assignedAccountId.isNullOrBlank()) {
                        repository.setAccountHasSession(window.assignedAccountId, true)
                    }
                    val refreshed = repository.getAllWindows()
                    withContext(Dispatchers.Default) {
                        LauncherShortcutHelper.syncDynamicShortcuts(app, refreshed)
                    }
                }
            } else if (hasCookies && window.isMultiAccountWindow && !window.assignedAccountId.isNullOrBlank()) {
                val acct = latestAccounts.value.firstOrNull { it.id == window.assignedAccountId }
                if (acct != null && !acct.hasSession) {
                    viewModelScope.launch(Dispatchers.IO) {
                        repository.setAccountHasSession(acct.id, true)
                    }
                }
            }
        }
        if (url.startsWith("https://")) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.updateWindowUrl(windowId, url)
            }
        }
    }

    override fun onPageError(windowId: String, url: String, message: String, isAuthRestriction: Boolean) {
        _runtimeMap.update { map ->
            val prev = map[windowId] ?: WindowRuntimeInfo()
            map + (windowId to prev.copy(
                status = WindowRuntimeStatus.ERROR,
                isLoading = false,
                lastError = message,
                isAuthRestrictionLikely = isAuthRestriction
            ))
        }
    }

    override fun onRenderProcessGone(windowId: String, didCrash: Boolean) {
        _runtimeMap.update { map ->
            val prev = map[windowId] ?: WindowRuntimeInfo()
            map + (windowId to prev.copy(
                status = WindowRuntimeStatus.ERROR,
                isLoading = false,
                isRendererCrashed = true,
                lastError = if (didCrash) {
                    "This window's renderer crashed. Other windows remain running safely."
                } else {
                    "Android reclaimed this window's renderer due to memory pressure."
                }
            ))
        }
    }

    override fun onFileChooserRequested(
        windowId: String,
        params: WebChromeClient.FileChooserParams,
        callback: ValueCallback<Array<Uri>>
    ) {
        _fileChooserRequest.tryEmit(PendingFileChooser(windowId, params, callback))
    }

    override fun onPermissionRequested(prompt: WebPermissionPrompt) {
        _permissionPrompt.value = prompt
    }

    override fun onPermissionRequestCancelled(windowId: String) {
        // WebView has already canceled the request; clear stale UI without responding twice.
        if (_permissionPrompt.value?.windowId == windowId) {
            _permissionPrompt.value = null
        }
    }

    override fun onPopupRequested(request: WebPopupRequest) {
        _popupRequest.value = request
    }

    override fun onDownloadRequested(
        windowId: String,
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
        contentLength: Long
    ) {
        val window = latestWindows.value.firstOrNull { it.id == windowId } ?: return
        // Android correctly blocks cleartext downloads because the app has a strict
        // network security policy. Some sites still expose an HTTP download URL even
        // when the same resource is available over HTTPS. Upgrade only the standard
        // HTTP endpoint; never enable cleartext traffic or follow an insecure URL.
        val secureUrl = secureDownloadUrl(url)
        if (secureUrl == null) {
            _toastMessage.tryEmit("This download has no safe HTTPS URL. Ask the site for a secure download link.")
            return
        }
        val rawName = URLUtil.guessFileName(secureUrl, contentDisposition, mimeType)
        val safeName = UrlUtils.sanitizeFilename(rawName)
        runCatching {
            val request = DownloadManager.Request(Uri.parse(secureUrl)).apply {
                setTitle(safeName)
                setDescription("Downloaded from ${window.displayLabel}")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
                if (userAgent.isNotBlank()) addRequestHeader("User-Agent", userAgent)
                // Strictly pull cookies from THIS window's isolated profile (never the global singleton!).
                profileManager.getCookieHeaderForDownload(window.profileName, secureUrl)?.let { cookie ->
                    if (cookie.isNotBlank()) addRequestHeader("Cookie", cookie)
                }
            }
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val dmId = dm.enqueue(request)
            viewModelScope.launch(Dispatchers.IO) {
                repository.recordDownload(
                    DownloadRecordEntity(
                        id = UUID.randomUUID().toString(),
                        windowId = windowId,
                        windowTitle = window.displayLabel,
                        filename = safeName,
                        host = UrlUtils.extractSafeHost(url),
                        mimeType = mimeType.ifBlank { "application/octet-stream" },
                        contentLength = contentLength,
                        downloadManagerId = dmId,
                        status = "Queued",
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
            _toastMessage.tryEmit("Downloading $safeName…")
        }.onFailure {
            _toastMessage.tryEmit("Download could not start on this device.")
        }
    }

    private fun secureDownloadUrl(rawUrl: String): String? {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (uri.host.isNullOrBlank()) return null
        return when (scheme) {
            "https" -> uri.toString()
            "http" -> {
                // Only upgrade the default HTTP port. A custom port may not speak TLS.
                if (uri.port != -1 && uri.port != 80) return null
                uri.buildUpon().scheme("https").apply {
                    if (uri.port == 80) port(-1)
                }.build().toString()
            }
            else -> null
        }
    }

    override fun onExternalSchemeRequested(windowId: String, uri: Uri) {
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme == "mailto" || scheme == "tel") {
            runCatching {
                app.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
        }
    }
    // endregion

    private data class CoreData(
        val windows: List<WorkspaceWindow>,
        val accounts: List<PlatformAccount>,
        val customPlatforms: List<PlatformSpec>,
        val downloads: List<DownloadRecordEntity>,
        val prefs: AppPreferences
    )

    private data class LocalUi(
        val dest: AppDestination,
        val activeId: String?,
        val splitIds: List<String>,
        val ratios: SplitLayoutRatios,
        val runtime: Map<String, WindowRuntimeInfo>
    )

    private data class MetaUi(
        val capabilities: IsolationCapabilities?,
        val poolMetrics: PoolMetrics?,
        val auditResult: IsolationAuditResult?,
        val headerCollapsed: Boolean,
        val maximizedPaneWindowId: String?,
        val initialized: Boolean
    )
}
