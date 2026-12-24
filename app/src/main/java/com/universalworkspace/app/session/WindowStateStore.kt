package com.universalworkspace.app.session

import android.content.Context
import android.os.Bundle
import android.os.Parcel
import android.webkit.WebView
import androidx.annotation.UiThread
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.File

/**
 * Persists serialized WebView navigation history & scroll state into app-private internal
 * storage (`filesDir/window_states/<windowId>.bin`) using atomic temp-file writes.
 *
 * Uses [WebViewCompat.saveState] with a safe byte budget when supported so heavy sessions
 * never trigger TransactionTooLargeException during process transitions.
 */
class WindowStateStore(context: Context) {
    private val stateDir: File = File(context.filesDir, "window_states").apply {
        if (!exists()) mkdirs()
    }

    private fun fileFor(windowId: String): File {
        val safeId = windowId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(stateDir, "$safeId.bin")
    }

    @UiThread
    fun saveState(webView: WebView, windowId: String, maxSizeBytes: Int = MAX_BUNDLE_BYTES): Boolean {
        return runCatching {
            val bundle = Bundle()
            if (WebViewFeature.isFeatureSupported(WebViewFeature.SAVE_STATE)) {
                WebViewCompat.saveState(webView, bundle, maxSizeBytes, false)
            } else {
                webView.saveState(bundle)
            }
            if (bundle.isEmpty) return false

            val parcel = Parcel.obtain()
            val bytes = try {
                bundle.writeToParcel(parcel, 0)
                parcel.marshall()
            } finally {
                parcel.recycle()
            }

            if (bytes.isEmpty() || bytes.size > maxSizeBytes * 2) return false

            val target = fileFor(windowId)
            val tmp = File(stateDir, "${target.name}.tmp")
            tmp.writeBytes(bytes)
            try {
                java.nio.file.Files.move(
                    tmp.toPath(),
                    target.toPath(),
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                // Keep the previous state intact until the replacement is ready.
                java.nio.file.Files.move(
                    tmp.toPath(),
                    target.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                )
            }
            true
        }.getOrDefault(false)
    }

    @UiThread
    fun restoreState(webView: WebView, windowId: String): Boolean {
        val target = fileFor(windowId)
        if (!target.exists() || target.length() == 0L) return false

        return runCatching {
            val bytes = target.readBytes()
            val parcel = Parcel.obtain()
            val bundle = try {
                parcel.unmarshall(bytes, 0, bytes.size)
                parcel.setDataPosition(0)
                Bundle().apply {
                    readFromParcel(parcel)
                    classLoader = WebView::class.java.classLoader
                }
            } finally {
                parcel.recycle()
            }
            val list = webView.restoreState(bundle)
            list != null && list.size > 0
        }.onFailure {
            // Stale/corrupted state across System WebView updates: drop safely without crashing.
            target.delete()
        }.getOrDefault(false)
    }

    fun deleteState(windowId: String) {
        runCatching { fileFor(windowId).delete() }
    }

    fun clearAllStates() {
        runCatching {
            stateDir.listFiles()?.forEach { it.delete() }
        }
    }

    companion object {
        private const val MAX_BUNDLE_BYTES = 512 * 1024 // 512 KB per window cap
    }
}
