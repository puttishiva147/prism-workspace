package com.universalworkspace.app.webview

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.view.ViewGroup
import android.webkit.WebView
import androidx.annotation.UiThread
import com.universalworkspace.app.data.LayoutMath
import com.universalworkspace.app.data.MemoryBudgetMode
import com.universalworkspace.app.data.UserAgentMode
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.session.ProfileManager
import com.universalworkspace.app.session.WindowStateStore

data class PoolMetrics(
    val liveCount: Int,
    val visibleCount: Int,
    val sleepingCount: Int,
    val availableRamMb: Long,
    val totalRamMb: Long,
    val isLowMemory: Boolean
)

/**
 * Lifecycle-aware, memory-conscious LRU pool of live [WebView] instances.
 *
 * Each window's WebView stays alive across swipe-pager transitions, split-screen layout
 * switches, and window manager toggles by safely detaching/reattaching its View parent.
 * No unnecessary reloads ever happen when switching windows!
 *
 * When Android reports memory pressure (or hidden count exceeds the user's memory budget),
 * oldest HIDDEN background WebViews are gracefully saved to disk ([WindowStateStore]) and
 * destroyed while keeping their isolated Chromium profile cookies/sessions intact on disk.
 */
class WebViewPool(
    private val context: Context,
    private val profileManager: ProfileManager,
    private val stateStore: WindowStateStore
) {
    private data class Entry(
        val windowId: String,
        val profileName: String,
        val webView: WebView,
        var lastTouchedMs: Long
    )

    private val entries = LinkedHashMap<String, Entry>()
    private var visibleIds: Set<String> = emptySet()

    @UiThread
    fun getOrCreate(
        window: WorkspaceWindow,
        callbacks: WindowWebCallbacks,
        restoreNavigationState: Boolean,
        allowThirdPartyCookies: Boolean,
        safeBrowsingEnabled: Boolean,
        darkModePreferred: Boolean
    ): WebView {
        entries[window.id]?.let { existing ->
            existing.lastTouchedMs = System.currentTimeMillis()
            return existing.webView
        }

        // Fresh WebView: bind isolated Chromium profile IMMEDIATELY before any other call.
        val webView = WebView(context)
        profileManager.bindProfileToNewWebView(webView, window.profileName)

        configureIsolatedWebViewSettings(
            webView = webView,
            profileManager = profileManager,
            profileName = window.profileName,
            userAgentMode = window.userAgentMode,
            allowThirdPartyCookies = allowThirdPartyCookies,
            safeBrowsingEnabled = safeBrowsingEnabled,
            darkModePreferred = darkModePreferred,
            customZoomPercent = window.customZoomPercent
        )

        webView.webViewClient = WorkspaceWebViewClient(window.id, callbacks)
        webView.webChromeClient = WorkspaceWebChromeClient(window.id, window.profileName, callbacks)
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            callbacks.onDownloadRequested(
                window.id,
                url.orEmpty(),
                userAgent.orEmpty(),
                contentDisposition.orEmpty(),
                mimeType.orEmpty(),
                contentLength
            )
        }

        // Restore navigation history/scroll state if saved on disk, else load saved URL.
        val restored = if (restoreNavigationState) {
            stateStore.restoreState(webView, window.id)
        } else {
            false
        }
        if (!restored) {
            val targetUrl = window.currentUrl.ifBlank { window.initialUrl }
            if (targetUrl.isNotBlank()) {
                webView.loadUrl(targetUrl)
            }
        }

        entries[window.id] = Entry(
            windowId = window.id,
            profileName = window.profileName,
            webView = webView,
            lastTouchedMs = System.currentTimeMillis()
        )
        return webView
    }

    @UiThread
    fun getLiveWebView(windowId: String): WebView? = entries[windowId]?.webView

    @UiThread
    fun isLive(windowId: String): Boolean = entries.containsKey(windowId)

    @UiThread
    fun updateVisibleWindows(ids: Set<String>) {
        visibleIds = ids
        val now = System.currentTimeMillis()
        ids.forEach { id ->
            entries[id]?.let { entry ->
                entry.lastTouchedMs = now
                entry.webView.onResume()
                entry.webView.resumeTimers()
            }
        }
    }

    @UiThread
    fun applyUserAgentMode(windowId: String, mode: UserAgentMode, reload: Boolean = true) {
        val entry = entries[windowId] ?: return
        val defaultUa = android.webkit.WebSettings.getDefaultUserAgent(context)
        entry.webView.settings.userAgentString = when (mode) {
            UserAgentMode.DEFAULT -> defaultUa
            UserAgentMode.DESKTOP -> defaultUa
                .replace("Android", "X11; Linux x86_64")
                .replace("Mobile ", "")
                .replace(Regex(";\\s*wv"), "")
            UserAgentMode.COMPACT -> defaultUa
        }
        if (reload) entry.webView.reload()
    }

    @UiThread
    fun applyThirdPartyCookiesToAll(allow: Boolean) {
        entries.values.forEach { entry ->
            profileManager.applyCookiePolicy(entry.webView, entry.profileName, allow)
        }
    }

    @UiThread
    fun applyDarkModeToAll(dark: Boolean) {
        if (!profileManager.isAlgorithmicDarkeningSupported) return
        entries.values.forEach { entry ->
            androidx.webkit.WebSettingsCompat.setAlgorithmicDarkeningAllowed(
                entry.webView.settings,
                dark
            )
        }
    }

    @UiThread
    fun saveAllLiveStates() {
        entries.values.forEach { entry ->
            stateStore.saveState(entry.webView, entry.windowId)
        }
    }

    /**
     * Suspends (saves state & destroys view) the least-recently-used HIDDEN windows
     * until hidden live count fits within the configured memory budget.
     * Visible windows (single or all active split panes) are never evicted here.
     */
    @UiThread
    fun enforceBudget(mode: MemoryBudgetMode, saveStateBeforeEvict: Boolean): List<String> {
        val info = readMemoryInfo()
        val limit = LayoutMath.computeWarmHiddenLimit(
            mode = mode,
            totalRamMb = info.totalRamMb,
            isLowRamDevice = info.isLowMemory
        )
        if (limit == Int.MAX_VALUE) return emptyList()

        val hiddenCandidates = entries.values
            .filter { it.windowId !in visibleIds }
            .sortedBy { it.lastTouchedMs }

        val excess = hiddenCandidates.size - limit
        if (excess <= 0) return emptyList()

        val evicted = mutableListOf<String>()
        hiddenCandidates.take(excess).forEach { entry ->
            if (saveStateBeforeEvict) {
                stateStore.saveState(entry.webView, entry.windowId)
            }
            destroyEntryInternal(entry.windowId)
            evicted.add(entry.windowId)
        }
        return evicted
    }

    @UiThread
    fun sleepAllHidden(saveStateBeforeEvict: Boolean): List<String> {
        val hiddenIds = entries.keys.filter { it !in visibleIds }
        hiddenIds.forEach { id ->
            val entry = entries[id] ?: return@forEach
            if (saveStateBeforeEvict) {
                stateStore.saveState(entry.webView, id)
            }
            destroyEntryInternal(id)
        }
        return hiddenIds
    }

    /**
     * Saves navigation history snapshot and destroys the live WebView instance for one window
     * WITHOUT wiping its isolated Chromium profile cookies or saved state file.
     */
    @UiThread
    fun saveAndSleepWindow(windowId: String, saveStateBeforeEvict: Boolean) {
        val entry = entries[windowId] ?: return
        if (saveStateBeforeEvict) {
            stateStore.saveState(entry.webView, windowId)
        }
        destroyEntryInternal(windowId)
    }

    @Suppress("DEPRECATION")
    @UiThread
    fun handleTrimMemory(level: Int, autoSleepEnabled: Boolean): List<String> {
        if (!autoSleepEnabled) return emptyList()
        return when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                saveAllLiveStates()
                sleepAllHidden(saveStateBeforeEvict = false)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                val hiddenCandidates = entries.values
                    .filter { it.windowId !in visibleIds }
                    .sortedBy { it.lastTouchedMs }
                val toEvict = (hiddenCandidates.size / 2).coerceAtLeast(if (hiddenCandidates.isNotEmpty()) 1 else 0)
                val evicted = mutableListOf<String>()
                hiddenCandidates.take(toEvict).forEach { entry ->
                    stateStore.saveState(entry.webView, entry.windowId)
                    destroyEntryInternal(entry.windowId)
                    evicted.add(entry.windowId)
                }
                evicted
            }
            else -> emptyList()
        }
    }

    @UiThread
    fun recreateAfterRendererCrash(
        window: WorkspaceWindow,
        callbacks: WindowWebCallbacks,
        allowThirdPartyCookies: Boolean,
        safeBrowsingEnabled: Boolean,
        darkModePreferred: Boolean
    ): WebView {
        destroyEntryInternal(window.id)
        return getOrCreate(
            window = window,
            callbacks = callbacks,
            restoreNavigationState = true,
            allowThirdPartyCookies = allowThirdPartyCookies,
            safeBrowsingEnabled = safeBrowsingEnabled,
            darkModePreferred = darkModePreferred
        )
    }

    @UiThread
    fun destroyWindow(windowId: String, deleteSavedState: Boolean) {
        destroyEntryInternal(windowId)
        if (deleteSavedState) {
            stateStore.deleteState(windowId)
        }
    }

    @UiThread
    fun clearLiveViewHistoryAndCache(windowId: String) {
        entries[windowId]?.webView?.let { wv ->
            wv.clearCache(true)
            wv.clearHistory()
            wv.clearFormData()
        }
        stateStore.deleteState(windowId)
    }

    @UiThread
    fun pauseAll() {
        entries.values.forEach { entry ->
            stateStore.saveState(entry.webView, entry.windowId)
            entry.webView.onPause()
        }
    }

    @UiThread
    fun resumeVisible() {
        entries.values.forEach { entry ->
            if (entry.windowId in visibleIds) {
                entry.webView.onResume()
                entry.webView.resumeTimers()
            }
        }
    }

    @UiThread
    fun destroyAll() {
        val ids = entries.keys.toList()
        ids.forEach { destroyEntryInternal(it) }
    }

    @UiThread
    fun metrics(totalWindows: Int): PoolMetrics {
        val mem = readMemoryInfo()
        val live = entries.size
        val vis = entries.keys.count { it in visibleIds }
        return PoolMetrics(
            liveCount = live,
            visibleCount = vis,
            sleepingCount = (totalWindows - live).coerceAtLeast(0),
            availableRamMb = mem.availableRamMb,
            totalRamMb = mem.totalRamMb,
            isLowMemory = mem.isLowMemory
        )
    }

    private fun destroyEntryInternal(windowId: String) {
        val entry = entries.remove(windowId) ?: return
        val wv = entry.webView
        runCatching {
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.webChromeClient = null
            wv.destroy()
        }
    }

    private data class DeviceMemorySnapshot(
        val availableRamMb: Long,
        val totalRamMb: Long,
        val isLowMemory: Boolean
    )

    private fun readMemoryInfo(): DeviceMemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val mb = 1024L * 1024L
        return DeviceMemorySnapshot(
            availableRamMb = mi.availMem / mb,
            totalRamMb = mi.totalMem / mb,
            isLowMemory = mi.lowMemory || (am?.isLowRamDevice == true)
        )
    }
}
