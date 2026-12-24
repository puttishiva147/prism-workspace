package com.universalworkspace.app.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.http.SslError
import android.graphics.Color
import androidx.webkit.WebSettingsCompat
import com.universalworkspace.app.data.UrlUtils
import com.universalworkspace.app.data.UserAgentMode
import com.universalworkspace.app.session.ProfileManager

data class WebPermissionPrompt(
    val windowId: String,
    val origin: String,
    val resources: List<String>,
    val isGeolocation: Boolean,
    val onGrant: () -> Unit,
    val onDeny: () -> Unit
)

data class WebPopupRequest(
    val windowId: String,
    val profileName: String,
    val resultMsg: Message
)

interface WindowWebCallbacks {
    fun onProgressChanged(windowId: String, progress: Int)
    fun onTitleChanged(windowId: String, title: String)
    fun onPageStarted(windowId: String, url: String)
    fun onPageFinished(windowId: String, url: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onPageError(windowId: String, url: String, message: String, isAuthRestriction: Boolean)
    fun onRenderProcessGone(windowId: String, didCrash: Boolean)
    fun onFileChooserRequested(windowId: String, params: WebChromeClient.FileChooserParams, callback: ValueCallback<Array<Uri>>)
    fun onPermissionRequested(prompt: WebPermissionPrompt)
    fun onPermissionRequestCancelled(windowId: String)
    fun onPopupRequested(request: WebPopupRequest)
    fun onDownloadRequested(windowId: String, url: String, userAgent: String, contentDisposition: String, mimeType: String, contentLength: Long)
    fun onExternalSchemeRequested(windowId: String, uri: Uri)
}

@SuppressLint("SetJavaScriptEnabled")
fun configureIsolatedWebViewSettings(
    webView: WebView,
    profileManager: ProfileManager,
    profileName: String,
    userAgentMode: UserAgentMode,
    allowThirdPartyCookies: Boolean,
    safeBrowsingEnabled: Boolean,
    darkModePreferred: Boolean,
    customZoomPercent: Int
) {
    val settings = webView.settings
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    @Suppress("DEPRECATION")
    settings.databaseEnabled = true
    settings.javaScriptCanOpenWindowsAutomatically = true
    settings.setSupportMultipleWindows(true)
    settings.loadWithOverviewMode = true
    settings.useWideViewPort = true
    settings.setSupportZoom(true)
    settings.builtInZoomControls = true
    settings.displayZoomControls = false
    settings.textZoom = customZoomPercent.coerceIn(75, 160)
    settings.mediaPlaybackRequiresUserGesture = true
    settings.allowFileAccess = false
    settings.allowContentAccess = true
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    settings.cacheMode = WebSettings.LOAD_DEFAULT
    settings.safeBrowsingEnabled = safeBrowsingEnabled
    settings.setGeolocationEnabled(true)

    // Legitimate layout-mode adjustment (never spoofs credentials or bypasses auth policies)
    val defaultUa = WebSettings.getDefaultUserAgent(webView.context)
    settings.userAgentString = when (userAgentMode) {
        UserAgentMode.DEFAULT -> defaultUa
        UserAgentMode.DESKTOP -> defaultUa
            .replace("Android", "X11; Linux x86_64")
            .replace("Mobile ", "")
            .replace(Regex(";\\s*wv"), "")
        UserAgentMode.COMPACT -> defaultUa
    }

    if (profileManager.isAlgorithmicDarkeningSupported) {
        WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, darkModePreferred)
    }

    webView.setBackgroundColor(if (darkModePreferred) Color.parseColor("#0C0C0B") else Color.parseColor("#F3F1EB"))
    webView.isVerticalScrollBarEnabled = true
    webView.isHorizontalScrollBarEnabled = true
    webView.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )

    profileManager.applyCookiePolicy(webView, profileName, allowThirdPartyCookies)
}

class WorkspaceWebViewClient(
    private val windowId: String,
    private val callbacks: WindowWebCallbacks
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val uri = request?.url ?: return false
        val scheme = uri.scheme?.lowercase().orEmpty()
        return when (scheme) {
            "https", "http", "about", "blob", "data" -> false
            else -> {
                callbacks.onExternalSchemeRequested(windowId, uri)
                true
            }
        }
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!url.isNullOrBlank()) {
            callbacks.onPageStarted(windowId, url)
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        if (view != null && !url.isNullOrBlank()) {
            callbacks.onPageFinished(
                windowId = windowId,
                url = url,
                canGoBack = view.canGoBack(),
                canGoForward = view.canGoForward()
            )
        }
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?
    ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame != true) return
        val desc = error?.description?.toString().orEmpty()
        val url = request.url?.toString().orEmpty()
        val isAuthIssue = UrlUtils.isLikelyEmbeddedAuthRestriction(url, desc)
        callbacks.onPageError(
            windowId = windowId,
            url = url,
            message = if (desc.isNotBlank()) desc else "Unable to load this web application.",
            isAuthRestriction = isAuthIssue
        )
    }

    override fun onReceivedHttpError(
        view: WebView?,
        request: WebResourceRequest?,
        errorResponse: WebResourceResponse?
    ) {
        super.onReceivedHttpError(view, request, errorResponse)
        if (request?.isForMainFrame != true) return
        val status = errorResponse?.statusCode ?: return
        if (status >= 400) {
            val url = request.url?.toString().orEmpty()
            val reason = errorResponse.reasonPhrase.orEmpty()
            val isAuthIssue = status == 403 || UrlUtils.isLikelyEmbeddedAuthRestriction(url, reason)
            if (status == 403 || status >= 500) {
                callbacks.onPageError(
                    windowId = windowId,
                    url = url,
                    message = "HTTP $status ${reason.ifBlank { "Error loading page" }}".trim(),
                    isAuthRestriction = isAuthIssue
                )
            }
        }
    }

    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?
    ) {
        // Never bypass SSL verification errors.
        handler?.cancel()
        val url = error?.url.orEmpty()
        callbacks.onPageError(
            windowId = windowId,
            url = url,
            message = "Secure HTTPS connection failed (SSL certificate error). Connection was safely blocked.",
            isAuthRestriction = false
        )
    }

    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        val didCrash = detail?.didCrash() == true
        callbacks.onRenderProcessGone(windowId, didCrash)
        // Return true to prevent crashing the entire host application; WebViewPool replaces the dead instance.
        return true
    }
}

class WorkspaceWebChromeClient(
    private val windowId: String,
    private val profileName: String,
    private val callbacks: WindowWebCallbacks
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        callbacks.onProgressChanged(windowId, newProgress)
    }

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        if (!title.isNullOrBlank()) {
            callbacks.onTitleChanged(windowId, title)
        }
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?
    ): Boolean {
        if (filePathCallback == null || fileChooserParams == null) return false
        callbacks.onFileChooserRequested(windowId, fileChooserParams, filePathCallback)
        return true
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        if (request == null) return
        val requested = request.resources?.toList().orEmpty()
        // WebView may add new protected resource types in future releases.
        // Only expose the explicitly supported camera/microphone/DRM resources.
        val supported = requested.filter { resource ->
            resource == PermissionRequest.RESOURCE_AUDIO_CAPTURE ||
                resource == PermissionRequest.RESOURCE_VIDEO_CAPTURE ||
                resource == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
        }
        if (supported.isEmpty()) {
            request.deny()
            return
        }

        val origin = request.origin?.host ?: "this website"
        callbacks.onPermissionRequested(
            WebPermissionPrompt(
                windowId = windowId,
                origin = origin,
                resources = supported,
                isGeolocation = false,
                onGrant = { request.grant(supported.toTypedArray()) },
                onDeny = { request.deny() }
            )
        )
    }

    override fun onPermissionRequestCanceled(request: PermissionRequest?) {
        super.onPermissionRequestCanceled(request)
        callbacks.onPermissionRequestCancelled(windowId)
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?
    ) {
        if (origin.isNullOrBlank() || callback == null) {
            callback?.invoke(origin, false, false)
            return
        }
        val safeOrigin = UrlUtils.extractSafeHost(origin).ifBlank { origin }
        callbacks.onPermissionRequested(
            WebPermissionPrompt(
                windowId = windowId,
                origin = safeOrigin,
                resources = listOf("LOCATION"),
                isGeolocation = true,
                onGrant = { callback.invoke(origin, true, false) },
                onDeny = { callback.invoke(origin, false, false) }
            )
        )
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?
    ): Boolean {
        if (resultMsg == null) return false
        callbacks.onPopupRequested(
            WebPopupRequest(
                windowId = windowId,
                profileName = profileName,
                resultMsg = resultMsg
            )
        )
        return true
    }
}
