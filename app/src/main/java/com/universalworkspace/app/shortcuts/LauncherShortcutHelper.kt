package com.universalworkspace.app.shortcuts

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.universalworkspace.app.MainActivity
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.WorkspaceWindow
import java.util.Locale

enum class PinShortcutResult {
    REQUESTED,
    UNSUPPORTED,
    FAILED
}

/**
 * Manages real Android home-screen & dynamic app-icon shortcuts for saved AI accounts.
 *
 * Tapping any shortcut deep-links directly into [MainActivity] with [EXTRA_WINDOW_ID],
 * restoring that account's isolated Chromium profile and session without forcing re-login.
 */
object LauncherShortcutHelper {
    const val ACTION_OPEN_WINDOW = "com.universalworkspace.app.action.OPEN_WINDOW"
    const val EXTRA_WINDOW_ID = "com.universalworkspace.app.extra.WINDOW_ID"

    private const val SHORTCUT_PREFIX = "prism_win_"

    fun shortcutIdForWindow(windowId: String): String = "$SHORTCUT_PREFIX$windowId"

    fun buildOpenWindowIntent(context: Context, windowId: String): Intent {
        return Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_WINDOW
            putExtra(EXTRA_WINDOW_ID, windowId)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    }

    /**
     * Syncs Android dynamic launcher shortcuts (long-press Prism app icon) with saved accounts.
     */
    fun syncDynamicShortcuts(context: Context, windows: List<WorkspaceWindow>) {
        runCatching {
            val maxCount = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context)
                .coerceIn(1, 4)
            val saved = WorkspaceWindow.sortForHomeShortcuts(
                windows.filter { it.isSavedToHome }
            ).take(maxCount)

            val infos = saved.mapIndexed { rank, win ->
                val monogram = PlatformCatalog.findById(win.platformId)?.monogram
                    ?: PlatformCatalog.monogramForName(win.title)
                buildShortcutInfo(context, win, monogram, rank)
            }
            ShortcutManagerCompat.setDynamicShortcuts(context, infos)
        }
    }

    fun removeDynamicShortcut(context: Context, windowId: String) {
        runCatching {
            val id = shortcutIdForWindow(windowId)
            ShortcutManagerCompat.removeDynamicShortcuts(context, listOf(id))
            ShortcutManagerCompat.disableShortcuts(
                context,
                listOf(id),
                "This saved account was removed from Prism."
            )
        }
    }

    /**
     * Requests the Android launcher to place a persistent 1-tap shortcut card directly
     * onto the user's phone home screen for this isolated AI account.
     */
    fun requestPinAccountShortcut(
        context: Context,
        window: WorkspaceWindow,
        monogram: String
    ): PinShortcutResult {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return PinShortcutResult.UNSUPPORTED
        }
        return runCatching {
            val info = buildShortcutInfo(context, window, monogram, rank = 0)
            val ok = ShortcutManagerCompat.requestPinShortcut(context, info, null)
            if (ok) PinShortcutResult.REQUESTED else PinShortcutResult.FAILED
        }.getOrDefault(PinShortcutResult.FAILED)
    }

    private fun buildShortcutInfo(
        context: Context,
        window: WorkspaceWindow,
        monogram: String,
        rank: Int
    ): ShortcutInfoCompat {
        val shortLabel = window.shortcutDisplayName.take(24)
        val longLabel = window.shortcutDisplayName.take(48)
        val iconBitmap = renderInstrumentShortcutIcon(monogram)
        return ShortcutInfoCompat.Builder(context, shortcutIdForWindow(window.id))
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(buildOpenWindowIntent(context, window.id))
            .setRank(rank)
            .build()
    }

    /**
     * Renders a crisp Anodized Instrument square launcher shortcut icon:
     * warm obsidian chassis (#0E0E0C), milled border (#31302A), Signal Vermilion
     * datum strip (#FF5C28), and geometric warm ivory monogram (#F4F1EA).
     */
    private fun renderInstrumentShortcutIcon(rawMonogram: String): Bitmap {
        val size = 192
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0E0E0C.toInt()
            style = Paint.Style.FILL
        }
        val radius = size * 0.22f
        val outerRect = RectF(4f, 4f, size - 4f, size - 4f)
        canvas.drawRoundRect(outerRect, radius, radius, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF31302A.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(outerRect, radius, radius, borderPaint)

        // Signature Signal Vermilion top datum bar
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFF5C28.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(size * 0.26f, size * 0.14f, size * 0.74f, size * 0.20f),
            6f,
            6f,
            accentPaint
        )

        val label = rawMonogram.trim().uppercase(Locale.US).take(2).ifBlank { "AI" }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF4F1EA.toInt()
            textAlign = Paint.Align.CENTER
            textSize = if (label.length == 1) 78f else 66f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.04f
        }
        val fontMetrics = textPaint.fontMetrics
        val textY = (size * 0.56f) - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(label, size / 2f, textY, textPaint)

        // Tiny STG datum register dot bottom-right
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFF5C28.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRect(size * 0.72f, size * 0.78f, size * 0.79f, size * 0.85f, dotPaint)

        return bitmap
    }
}
