package com.universalworkspace.app.data

import java.net.URI
import java.util.Locale
import java.util.UUID

enum class ThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Daylight Light"),
    SYSTEM("Follow System")
}

enum class WorkspaceLayoutMode(val label: String, val paneCount: Int, val shortLabel: String) {
    SINGLE("Single Focus", 1, "1×1"),
    FREEFORM("Freeform Floating", 4, "Free"),
    SPLIT_2_VERTICAL("Split Top / Bottom", 2, "2↕"),
    SPLIT_2_HORIZONTAL("Split Side by Side", 2, "2↔"),
    SPLIT_3_TOP_WIDE("3-Pane Top Wide", 3, "3⊤"),
    SPLIT_3_LEFT_WIDE("3-Pane Left Wide", 3, "3⊢"),
    SPLIT_3_STACK("3-Pane Stacked", 3, "3☰"),
    GRID_4("4-Pane Grid", 4, "2×2")
}

enum class GestureMode(val label: String, val description: String) {
    STRIP_AND_EDGE("Indicator & Edge Swipe", "Swipe the window strip or screen edges to switch windows without interrupting web scrolling."),
    FULL_PAGER("Full Horizontal Pager", "Smoothly swipe anywhere horizontally between windows (may compete with horizontal web carousels)."),
    BUTTONS_ONLY("Buttons Only", "Disable horizontal swipe switching for uninterrupted canvas and chart interaction.")
}

enum class MemoryBudgetMode(val label: String, val maxWarmHidden: Int, val description: String) {
    AUTO("Adaptive (Recommended)", -1, "Automatically balances live background windows based on available device RAM."),
    LOW("Conservative (3 hidden)", 3, "Best for older devices or 4 GB RAM phones."),
    BALANCED("Balanced (6 hidden)", 6, "Keeps up to 6 background windows warm while visible panes stay live."),
    HIGH("Performance (12 hidden)", 12, "Minimizes reloads on 8–16 GB RAM devices."),
    UNLIMITED("Keep All Alive", Int.MAX_VALUE, "Never suspend hidden windows unless Android signals critical low memory.")
}

enum class UserAgentMode(val label: String) {
    DEFAULT("Android Mobile"),
    DESKTOP("Desktop Site"),
    COMPACT("Standard WebView")
}

enum class AppCategory(val label: String) {
    AI("AI Workspaces"),
    PRODUCTIVITY("Productivity"),
    CUSTOM("Custom Apps")
}

enum class WindowRuntimeStatus(val label: String) {
    VISIBLE("Active"),
    LIVE("Warm"),
    SLEEPING("Saved"),
    ERROR("Issue"),
    IDLE("Ready")
}

/**
 * Only applies to Multi-Account Windows ([WorkspaceWindow.isMultiAccountWindow] == true).
 * Normal Windows ignore this completely and behave exactly as before.
 */
enum class AccountAssignmentMode(val label: String, val shortLabel: String, val description: String) {
    FIXED(
        label = "Fixed Mode",
        shortLabel = "FIXED",
        description = "Permanently bound to the assigned account across restarts."
    ),
    FLEXIBLE(
        label = "Flexible Mode",
        shortLabel = "FLEX",
        description = "Switch between saved accounts anytime directly from the window header."
    )
}

/**
 * A persistent, isolated authentication identity belonging to a specific platform
 * (e.g., "ChatGPT – Account 1", "Claude – Account 2"). Backed by its own Chromium profile.
 * Managed independently from Normal Windows so accounts are never lost when closing windows.
 */
data class PlatformAccount(
    val id: String,
    val platformId: String,
    val accountName: String,
    val profileName: String,
    val hasSession: Boolean = false,
    val createdAt: Long,
    val lastUsedAt: Long,
    val sortOrder: Int
) {
    val shortProfileTag: String
        get() = profileName.removePrefix(WorkspaceWindow.PROFILE_PREFIX).take(6).uppercase(Locale.US)
}

data class PlatformSpec(
    val id: String,
    val name: String,
    val url: String,
    val category: AppCategory,
    val accentColorHex: Long,
    val monogram: String,
    val description: String,
    val compatibilityNote: String = "Runs in a dedicated isolated Chromium profile.",
    val isCustom: Boolean = false
)

data class WorkspaceWindow(
    val id: String,
    val title: String,
    val accountLabel: String,
    val platformId: String,
    val initialUrl: String,
    val currentUrl: String,
    val profileName: String,
    val sortOrder: Int,
    val isPinned: Boolean,
    val accentColorHex: Long,
    val userAgentMode: UserAgentMode,
    val customZoomPercent: Int,
    val createdAt: Long,
    val lastActiveAt: Long,
    val hasSession: Boolean = false,
    val isSavedToHome: Boolean = true,
    val isOpenInStage: Boolean = true,
    // Separate optional Multi-Account Workspace fields (always false / null for Normal Windows)
    val isMultiAccountWindow: Boolean = false,
    val assignedAccountId: String? = null,
    val accountAssignmentMode: AccountAssignmentMode = AccountAssignmentMode.FIXED,
    val isLocked: Boolean = false
) {
    val displayLabel: String
        get() = if (accountLabel.isNotBlank()) "$title · $accountLabel" else title

    val shortcutDisplayName: String
        get() = if (accountLabel.isNotBlank()) "$title – $accountLabel" else title

    val shortProfileTag: String
        get() = profileName.removePrefix(PROFILE_PREFIX).take(6).uppercase(Locale.US)

    val safeHost: String
        get() = UrlUtils.extractSafeHost(currentUrl.ifBlank { initialUrl })

    /**
     * Storage/pool key for live WebViews and saved navigation state snapshots.
     * Normal Windows strictly keep `id` unchanged; Multi-Account Windows isolate
     * per-(window, account) state so switching accounts never loses navigation history.
     */
    fun poolKeyForProfile(accountId: String? = assignedAccountId): String {
        return if (isMultiAccountWindow && !accountId.isNullOrBlank()) {
            "${id}__acct__${accountId}"
        } else {
            id
        }
    }

    companion object {
        const val PROFILE_PREFIX = "uw_win_"

        /**
         * Generates a strictly unique, Chromium-safe profile identifier containing only
         * lowercase letters, digits, and underscores. Never returns the default profile name.
         */
        fun generateIsolatedProfileName(): String {
            val token = UUID.randomUUID().toString().replace("-", "").lowercase(Locale.US)
            return "$PROFILE_PREFIX$token"
        }

        fun isValidIsolatedProfileName(name: String): Boolean {
            if (!name.startsWith(PROFILE_PREFIX)) return false
            val suffix = name.removePrefix(PROFILE_PREFIX)
            return suffix.length >= 16 && suffix.all { it.isLetterOrDigit() || it == '_' }
        }

        /**
         * Orders saved AI account shortcuts consistently: pinned accounts first,
         * then confirmed signed-in sessions, then most recently active.
         */
        fun sortForHomeShortcuts(windows: List<WorkspaceWindow>): List<WorkspaceWindow> {
            return windows.sortedWith(
                compareByDescending<WorkspaceWindow> { it.isPinned }
                    .thenByDescending { it.hasSession }
                    .thenByDescending { it.lastActiveAt }
                    .thenBy { it.sortOrder }
            )
        }
    }
}

data class WindowRuntimeInfo(
    val status: WindowRuntimeStatus = WindowRuntimeStatus.IDLE,
    val pageTitle: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val lastError: String? = null,
    val isAuthRestrictionLikely: Boolean = false,
    val isRendererCrashed: Boolean = false
)

data class SplitLayoutRatios(
    val primarySplit: Float = 0.5f,
    val secondarySplit: Float = 0.5f,
    val tertiarySplit: Float = 0.5f
) {
    fun clamped(): SplitLayoutRatios = copy(
        primarySplit = LayoutMath.clampRatio(primarySplit),
        secondarySplit = LayoutMath.clampRatio(secondarySplit),
        tertiarySplit = LayoutMath.clampRatio(tertiarySplit)
    )
}

object LayoutMath {
    const val MIN_RATIO = 0.22f
    const val MAX_RATIO = 0.78f

    fun clampRatio(value: Float): Float {
        if (value.isNaN() || value.isInfinite()) return 0.5f
        return value.coerceIn(MIN_RATIO, MAX_RATIO)
    }

    fun applyDelta(current: Float, deltaPx: Float, containerPx: Float): Float {
        if (containerPx <= 1f) return clampRatio(current)
        return clampRatio(current + (deltaPx / containerPx))
    }

    fun computeWarmHiddenLimit(mode: MemoryBudgetMode, totalRamMb: Long, isLowRamDevice: Boolean): Int {
        if (mode != MemoryBudgetMode.AUTO) return mode.maxWarmHidden
        return when {
            isLowRamDevice || totalRamMb <= 3500L -> 2
            totalRamMb <= 5500L -> 4
            totalRamMb <= 9000L -> 7
            else -> 12
        }
    }
}

object UrlUtils {
    /**
     * Normalizes a user-entered URL into a safe HTTPS URL.
     * Rejects javascript:, file:, content:, and malformed inputs.
     */
    fun normalizeUserUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val lower = trimmed.lowercase(Locale.US)
        if (lower.startsWith("javascript:") ||
            lower.startsWith("data:") ||
            lower.startsWith("file:") ||
            lower.startsWith("content:") ||
            lower.startsWith("vbscript:")
        ) {
            return null
        }

        // Scheme matching is case-insensitive (URI schemes are case-insensitive).
        // Remove the scheme by length instead of case-sensitive removePrefix(), which
        // previously malformed inputs such as "HtTp://example.com".
        val withoutScheme = when {
            lower.startsWith("https://") -> trimmed.substring(8)
            lower.startsWith("http://") -> trimmed.substring(7)
            else -> trimmed
        }
        if (withoutScheme.isBlank()) return null
        val withScheme = "https://$withoutScheme"

        return try {
            val uri = URI(withScheme)
            val host = uri.host ?: return null
            if (uri.rawUserInfo != null) return null
            if (!host.contains(".") && !host.equals("localhost", ignoreCase = true)) return null
            if (uri.scheme?.lowercase(Locale.US) != "https") return null
            uri.toASCIIString()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Returns only the host name so logs, metadata badges, and UI never expose
     * OAuth codes, magic-link tokens, or query parameters.
     */
    fun extractSafeHost(url: String): String {
        return try {
            val host = URI(url).host.orEmpty()
            host.removePrefix("www.")
        } catch (_: Exception) {
            ""
        }
    }

    fun isLikelyEmbeddedAuthRestriction(url: String?, description: String?): Boolean {
        val haystack = "${url.orEmpty()} ${description.orEmpty()}".lowercase(Locale.US)
        return haystack.contains("disallowed_useragent") ||
            haystack.contains("error=disallowed_useragent") ||
            haystack.contains("use secure browser") ||
            haystack.contains("not secure") && haystack.contains("google") ||
            haystack.contains("passkey") && haystack.contains("not supported") ||
            haystack.contains("x-frame-options")
    }

    fun sanitizeFilename(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").trim('.')
        return cleaned.ifBlank { "download_${System.currentTimeMillis()}" }.take(120)
    }
}

/**
 * Normalized (0..1 relative to canvas) geometry for freely movable, resizable floating windows.
 */
data class FreeformWindowBounds(
    val x: Float = 0.04f,
    val y: Float = 0.04f,
    val width: Float = 0.86f,
    val height: Float = 0.56f,
    val zIndex: Int = 0,
    val isMinimized: Boolean = false
) {
    fun clamped(): FreeformWindowBounds {
        val w = width.takeIf { !it.isNaN() && !it.isInfinite() }?.coerceIn(MIN_WIDTH, 1f) ?: 0.86f
        val h = height.takeIf { !it.isNaN() && !it.isInfinite() }?.coerceIn(MIN_HEIGHT, 1f) ?: 0.56f
        val maxX = (1f - MIN_VISIBLE_EDGE).coerceAtLeast(0f)
        val maxY = (1f - MIN_VISIBLE_EDGE).coerceAtLeast(0f)
        val safeX = x.takeIf { !it.isNaN() && !it.isInfinite() }?.coerceIn(-w + MIN_VISIBLE_EDGE, maxX) ?: 0.04f
        val safeY = y.takeIf { !it.isNaN() && !it.isInfinite() }?.coerceIn(0f, maxY) ?: 0.04f
        return copy(x = safeX, y = safeY, width = w, height = h)
    }

    companion object {
        const val MIN_WIDTH = 0.36f
        const val MIN_HEIGHT = 0.24f
        const val MIN_VISIBLE_EDGE = 0.14f

        fun cascadedForIndex(index: Int): FreeformWindowBounds {
            val step = index % 5
            return FreeformWindowBounds(
                x = (0.03f + step * 0.045f).coerceAtMost(0.24f),
                y = (0.02f + step * 0.075f).coerceAtMost(0.36f),
                width = 0.84f,
                height = 0.52f,
                zIndex = index,
                isMinimized = false
            ).clamped()
        }
    }
}

object FreeformBoundsCodec {
    fun encode(map: Map<String, FreeformWindowBounds>): String {
        return map.entries.joinToString(";") { (id, b) ->
            val c = b.clamped()
            "$id|${c.x}|${c.y}|${c.width}|${c.height}|${c.zIndex}|${if (c.isMinimized) 1 else 0}"
        }
    }

    fun decode(raw: String): Map<String, FreeformWindowBounds> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, FreeformWindowBounds>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("|")
            if (parts.size < 7) return@forEach
            val id = parts[0]
            if (id.isBlank()) return@forEach
            val parsed = runCatching {
                FreeformWindowBounds(
                    x = parts[1].toFloat(),
                    y = parts[2].toFloat(),
                    width = parts[3].toFloat(),
                    height = parts[4].toFloat(),
                    zIndex = parts[5].toInt(),
                    isMinimized = parts[6] == "1"
                ).clamped()
            }.getOrNull() ?: return@forEach
            out[id] = parsed
        }
        return out
    }
}

