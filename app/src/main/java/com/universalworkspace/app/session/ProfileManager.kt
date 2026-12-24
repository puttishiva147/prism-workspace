package com.universalworkspace.app.session

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.annotation.UiThread
import androidx.core.content.ContextCompat
import androidx.webkit.Profile
import androidx.webkit.ProfileStore
import androidx.webkit.WebStorageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.universalworkspace.app.data.WorkspaceWindow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class IsolationCapabilities(
    val multiProfileSupported: Boolean,
    val deleteBrowsingDataSupported: Boolean,
    val saveStateCompatSupported: Boolean,
    val algorithmicDarkeningSupported: Boolean,
    val webViewPackageName: String,
    val webViewVersionName: String,
    val activeProfileCount: Int,
    val registeredProfileNames: List<String>
)

data class IsolationAuditResult(
    val passed: Boolean,
    val checks: List<IsolationCheckItem>,
    val summary: String
)

data class IsolationCheckItem(
    val title: String,
    val passed: Boolean,
    val detail: String
)

/**
 * Manages true Chromium-level multi-profile isolation using AndroidX WebKit's
 * [ProfileStore] and [WebViewCompat.setProfile].
 *
 * Each workspace window is bound to a unique, non-default named [Profile] BEFORE
 * any navigation or storage read occurs. Each profile owns an isolated:
 * - Cookie jar ([Profile.getCookieManager])
 * - DOM/IndexedDB/CacheStorage/ServiceWorker store ([Profile.getWebStorage])
 * - Geolocation permissions ([Profile.getGeolocationPermissions])
 * - HTTP disk cache partition
 *
 * IMPORTANT: Never logs cookies, tokens, session URLs, or auth credentials.
 */
class ProfileManager(private val context: Context) {

    val isMultiProfileSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    val isDeleteBrowsingDataSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA)

    val isSaveStateCompatSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.SAVE_STATE)

    val isAlgorithmicDarkeningSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)

    @UiThread
    fun getCapabilities(): IsolationCapabilities {
        val pkg = WebViewCompat.getCurrentWebViewPackage(context)
        val profileNames = if (isMultiProfileSupported) {
            runCatching { ProfileStore.getInstance().allProfileNames }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        return IsolationCapabilities(
            multiProfileSupported = isMultiProfileSupported,
            deleteBrowsingDataSupported = isDeleteBrowsingDataSupported,
            saveStateCompatSupported = isSaveStateCompatSupported,
            algorithmicDarkeningSupported = isAlgorithmicDarkeningSupported,
            webViewPackageName = pkg?.packageName ?: "Unknown",
            webViewVersionName = pkg?.versionName ?: "Unavailable",
            activeProfileCount = profileNames.size,
            registeredProfileNames = profileNames
        )
    }

    /**
     * Binds a freshly constructed [WebView] to the window's dedicated Chromium profile.
     * MUST be invoked immediately after `WebView(context)` and BEFORE any navigation,
     * `evaluateJavascript`, or `getProfile()` call.
     *
     * Returns true if genuine profile isolation was applied; false if the device's
     * Android System WebView does not support [WebViewFeature.MULTI_PROFILE].
     */
    @UiThread
    fun bindProfileToNewWebView(webView: WebView, profileName: String): Boolean {
        if (!isMultiProfileSupported) return false
        require(WorkspaceWindow.isValidIsolatedProfileName(profileName)) {
            "Refusing to bind non-isolated profile identifier"
        }
        WebViewCompat.setProfile(webView, profileName)
        return true
    }

    /**
     * Returns the [Profile] scoped exclusively to [profileName], or null when
     * multi-profile is unavailable on the installed System WebView.
     */
    @UiThread
    fun getOrCreateProfile(profileName: String): Profile? {
        if (!isMultiProfileSupported) return null
        if (!WorkspaceWindow.isValidIsolatedProfileName(profileName)) return null
        return ProfileStore.getInstance().getOrCreateProfile(profileName)
    }

    /**
     * Returns the CookieManager strictly scoped to [profileName].
     * Returns null when multi-profile is unsupported rather than silently leaking
     * cookies from the global singleton store.
     */
    @UiThread
    fun getCookieManagerForProfile(profileName: String): CookieManager? {
        return getOrCreateProfile(profileName)?.cookieManager
    }

    /**
     * Returns the WebStorage strictly scoped to [profileName].
     */
    @UiThread
    fun getWebStorageForProfile(profileName: String): WebStorage? {
        return getOrCreateProfile(profileName)?.webStorage
    }

    /**
     * Configures per-profile cookie policy on the given WebView.
     * Third-party cookies can be enabled strictly inside a single account's isolated
     * profile for OAuth/SSO redirects without sharing anything across other accounts.
     */
    @UiThread
    fun applyCookiePolicy(
        webView: WebView,
        profileName: String,
        allowThirdPartyCookies: Boolean
    ) {
        val cookieManager = getCookieManagerForProfile(profileName) ?: return
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, allowThirdPartyCookies)
    }

    /**
     * Reads the cookie header strictly from [profileName] for authenticated downloads.
     * Never prints or logs the returned header.
     */
    @UiThread
    fun getCookieHeaderForDownload(profileName: String, url: String): String? {
        val cookieManager = getCookieManagerForProfile(profileName) ?: return null
        return cookieManager.getCookie(url)
    }

    /**
     * Checks strictly whether [profileName] currently holds any stored cookies for [url].
     * Returns only a boolean — NEVER logs, exposes, or persists cookie values.
     */
    @UiThread
    fun hasStoredCookies(profileName: String, url: String): Boolean {
        if (!isMultiProfileSupported || url.isBlank()) return false
        return runCatching {
            val cookieManager = getCookieManagerForProfile(profileName) ?: return false
            !cookieManager.getCookie(url).isNullOrBlank()
        }.getOrDefault(false)
    }

    /**
     * Forces Chromium to commit the isolated profile's cookie database to disk immediately
     * so authenticated sessions survive sudden process termination, crashes, and device reboots.
     */
    @UiThread
    fun flushProfileCookies(profileName: String) {
        if (!isMultiProfileSupported) return
        runCatching {
            getCookieManagerForProfile(profileName)?.flush()
        }
    }

    /**
     * Flushes every configured isolated window profile cookie jar to persistent storage.
     */
    @UiThread
    fun flushAllProfileCookies(windows: List<WorkspaceWindow>) {
        if (!isMultiProfileSupported) return
        windows.map { it.profileName }.distinct().forEach { name ->
            flushProfileCookies(name)
        }
    }

    /**
     * Erases all cookies, cache, IndexedDB, localStorage, and service-worker data
     * strictly inside [profileName], leaving EVERY other window's session untouched.
     *
     * Returns true when profile-scoped deletion completed.
     */
    @UiThread
    suspend fun clearSingleProfileData(profileName: String): Boolean {
        if (!isMultiProfileSupported) return false
        val profile = getOrCreateProfile(profileName) ?: return false
        val webStorage = profile.webStorage
        val cookieManager = profile.cookieManager

        // Clear cookies strictly inside this profile
        suspendCancellableCoroutine { cont ->
            cookieManager.removeAllCookies {
                cookieManager.flush()
                if (cont.isActive) cont.resume(Unit)
            }
        }

        // Clear modern WebStorage / IndexedDB / CacheStorage / HTTP cache for this profile only
        if (isDeleteBrowsingDataSupported) {
            val executor = ContextCompat.getMainExecutor(context)
            suspendCancellableCoroutine { cont ->
                WebStorageCompat.deleteBrowsingData(webStorage, executor) {
                    if (cont.isActive) cont.resume(Unit)
                }
            }
        }
        webStorage.deleteAllData()
        profile.geolocationPermissions.clearAll()
        return true
    }

    /**
     * Must be called during cold app startup (Application.onCreate) BEFORE any WebView
     * accesses the queued profile names. Chromium forbids deleting an AwBrowserContext
     * that is already active in the current process (`kInUse`).
     */
    @UiThread
    fun drainPendingDeletionsOnStartup(profileNames: List<String>): Set<String> {
        if (!isMultiProfileSupported || profileNames.isEmpty()) return emptySet()
        val store = ProfileStore.getInstance()
        val deleted = mutableSetOf<String>()
        for (name in profileNames) {
            if (!WorkspaceWindow.isValidIsolatedProfileName(name)) {
                deleted.add(name)
                continue
            }
            val result = runCatching {
                val existed = store.deleteProfile(name)
                // If deleteProfile returns false it already does not exist -> safe to remove from queue.
                existed || !existed
            }.getOrDefault(false)
            if (result) {
                deleted.add(name)
            }
        }
        return deleted
    }

    /**
     * Runs a genuine, live runtime audit of the multi-profile isolation invariants.
     */
    @UiThread
    fun runIsolationAudit(
        windows: List<WorkspaceWindow>,
        accounts: List<com.universalworkspace.app.data.PlatformAccount> = emptyList()
    ): IsolationAuditResult {
        val checks = mutableListOf<IsolationCheckItem>()

        val multiOk = isMultiProfileSupported
        checks.add(
            IsolationCheckItem(
                title = "Chromium Multi-Profile Engine",
                passed = multiOk,
                detail = if (multiOk) {
                    "WebViewFeature.MULTI_PROFILE is supported by the installed System WebView."
                } else {
                    "MULTI_PROFILE unavailable. Update Android System WebView from Play Store for isolated accounts."
                }
            )
        )

        val allValidIds = windows.all { WorkspaceWindow.isValidIsolatedProfileName(it.profileName) } &&
            accounts.all { WorkspaceWindow.isValidIsolatedProfileName(it.profileName) }
        checks.add(
            IsolationCheckItem(
                title = "Non-Default Profile Assignment",
                passed = allValidIds,
                detail = if (allValidIds) {
                    "All ${windows.size} window(s) and ${accounts.size} saved account(s) use dedicated '${WorkspaceWindow.PROFILE_PREFIX}*' partitions."
                } else {
                    "One or more windows or accounts have an invalid profile identifier."
                }
            )
        )

        val normalWindows = windows.filter { !it.isMultiAccountWindow }
        val distinctNormalProfiles = normalWindows.map { it.profileName }.distinct().size
        val distinctAccountProfiles = accounts.map { it.profileName }.distinct().size
        val uniqueOk = distinctNormalProfiles == normalWindows.size && distinctAccountProfiles == accounts.size
        checks.add(
            IsolationCheckItem(
                title = "Zero Shared Profiles Across Accounts",
                passed = uniqueOk,
                detail = if (uniqueOk) {
                    "$distinctNormalProfiles normal window profile(s) + $distinctAccountProfiles distinct account profile(s)."
                } else {
                    "Unexpected duplicate profile mapping detected."
                }
            )
        )

        val distinctProfileNames = (normalWindows.map { it.profileName } + accounts.map { it.profileName }).distinct()
        val distinctCmOk = if (multiOk && distinctProfileNames.size >= 2) {
            val cookieManagers = distinctProfileNames.mapNotNull { getCookieManagerForProfile(it) }
            cookieManagers.map { System.identityHashCode(it) }.distinct().size == distinctProfileNames.size
        } else {
            multiOk
        }
        checks.add(
            IsolationCheckItem(
                title = "Separate CookieManager Instances",
                passed = distinctCmOk,
                detail = if (distinctProfileNames.size < 2) {
                    "Add 2+ windows or accounts to verify distinct CookieManager object identities."
                } else if (distinctCmOk) {
                    "Every distinct account holds its own isolated CookieManager instance."
                } else {
                    "Expected unique CookieManager instances per account."
                }
            )
        )

        val deleteSupported = isDeleteBrowsingDataSupported
        checks.add(
            IsolationCheckItem(
                title = "Per-Profile Data Erasure API",
                passed = deleteSupported,
                detail = if (deleteSupported) {
                    "WebStorageCompat.deleteBrowsingData available for surgical single-account wipe."
                } else {
                    "Using profile-scoped CookieManager + WebStorage.deleteAllData fallback."
                }
            )
        )

        val passed = checks.all { it.passed }
        val passCount = checks.count { it.passed }
        return IsolationAuditResult(
            passed = passed,
            checks = checks,
            summary = "$passCount / ${checks.size} isolation invariants verified"
        )
    }
}
