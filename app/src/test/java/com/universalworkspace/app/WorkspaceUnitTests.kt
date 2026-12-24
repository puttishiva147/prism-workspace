package com.universalworkspace.app

import com.universalworkspace.app.data.AppCategory
import com.universalworkspace.app.data.FreeformBoundsCodec
import com.universalworkspace.app.data.FreeformWindowBounds
import com.universalworkspace.app.data.LayoutMath
import com.universalworkspace.app.data.MemoryBudgetMode
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.SplitLayoutRatios
import com.universalworkspace.app.data.UrlUtils
import com.universalworkspace.app.data.UserAgentMode
import com.universalworkspace.app.data.WorkspaceLayoutMode
import com.universalworkspace.app.data.WorkspaceWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceUnitTests {

    @Test
    fun `generated isolated profile names are unique and strictly non-default`() {
        val count = 200
        val names = (1..count).map { WorkspaceWindow.generateIsolatedProfileName() }
        assertEquals(count, names.distinct().size)
        names.forEach { name ->
            assertTrue("Expected valid isolated profile name: $name", WorkspaceWindow.isValidIsolatedProfileName(name))
            assertNotEquals("Default", name)
            assertFalse(name.contains("-"))
        }
    }

    @Test
    fun `profile validator rejects default and malformed names`() {
        assertFalse(WorkspaceWindow.isValidIsolatedProfileName(""))
        assertFalse(WorkspaceWindow.isValidIsolatedProfileName("Default"))
        assertFalse(WorkspaceWindow.isValidIsolatedProfileName("uw_win_short"))
        assertFalse(WorkspaceWindow.isValidIsolatedProfileName("uw_win_bad-chars!123456789012"))
        assertFalse(WorkspaceWindow.isValidIsolatedProfileName("shared_profile_1234567890123456"))
    }

    @Test
    fun `url normalization upgrades http and rejects unsafe schemes`() {
        assertEquals("https://claude.ai", UrlUtils.normalizeUserUrl("claude.ai"))
        assertEquals("https://chatgpt.com/c/123", UrlUtils.normalizeUserUrl("http://chatgpt.com/c/123"))
        assertEquals("https://example.com/path", UrlUtils.normalizeUserUrl("HtTp://example.com/path"))
        assertEquals("https://example.com/path", UrlUtils.normalizeUserUrl("HTTPS://example.com/path"))
        assertNull(UrlUtils.normalizeUserUrl("https://user:password@example.com"))
        assertEquals("https://app.example.com", UrlUtils.normalizeUserUrl("  https://app.example.com  "))
        assertNull(UrlUtils.normalizeUserUrl(""))
        assertNull(UrlUtils.normalizeUserUrl("   "))
        assertNull(UrlUtils.normalizeUserUrl("javascript:alert(1)"))
        assertNull(UrlUtils.normalizeUserUrl("file:///etc/passwd"))
        assertNull(UrlUtils.normalizeUserUrl("data:text/html,<script>alert(1)</script>"))
        assertNull(UrlUtils.normalizeUserUrl("content://com.example/secret"))
        assertNull(UrlUtils.normalizeUserUrl("not a url"))
    }

    @Test
    fun `safe host extraction strips query tokens and www prefix`() {
        val oauthUrl = "https://www.perplexity.ai/auth/callback?code=SECRET_TOKEN&state=abc123"
        val host = UrlUtils.extractSafeHost(oauthUrl)
        assertEquals("perplexity.ai", host)
        assertFalse(host.contains("SECRET_TOKEN"))
        assertFalse(host.contains("code="))
    }

    @Test
    fun `embedded auth restriction detection identifies Google disallowed useragent`() {
        assertTrue(
            UrlUtils.isLikelyEmbeddedAuthRestriction(
                "https://accounts.google.com/o/oauth2/auth?error=disallowed_useragent",
                ""
            )
        )
        assertTrue(
            UrlUtils.isLikelyEmbeddedAuthRestriction(
                "https://accounts.google.com",
                "Use secure browser"
            )
        )
        assertFalse(
            UrlUtils.isLikelyEmbeddedAuthRestriction(
                "https://claude.ai",
                "net::ERR_INTERNET_DISCONNECTED"
            )
        )
    }

    @Test
    fun `filename sanitizer removes dangerous characters`() {
        val sanitized = UrlUtils.sanitizeFilename("../../my file?.pdf")
        assertFalse(sanitized.contains("/"))
        assertFalse(sanitized.contains("?"))
        assertTrue(sanitized.endsWith(".pdf"))
        assertNotNull(UrlUtils.sanitizeFilename("..."))
    }

    @Test
    fun `split layout ratio math clamps safely and handles zero container size`() {
        assertEquals(LayoutMath.MIN_RATIO, LayoutMath.clampRatio(-1.5f), 0.0001f)
        assertEquals(LayoutMath.MAX_RATIO, LayoutMath.clampRatio(2.0f), 0.0001f)
        assertEquals(0.5f, LayoutMath.clampRatio(Float.NaN), 0.0001f)
        assertEquals(0.5f, LayoutMath.clampRatio(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0.5f, LayoutMath.applyDelta(0.5f, 100f, 0f), 0.0001f)
        assertEquals(0.6f, LayoutMath.applyDelta(0.5f, 100f, 1000f), 0.0001f)

        val clamped = SplitLayoutRatios(0.05f, 0.99f, Float.NaN).clamped()
        assertEquals(LayoutMath.MIN_RATIO, clamped.primarySplit, 0.0001f)
        assertEquals(LayoutMath.MAX_RATIO, clamped.secondarySplit, 0.0001f)
        assertEquals(0.5f, clamped.tertiarySplit, 0.0001f)
    }

    @Test
    fun `adaptive memory budget scales cleanly with RAM tier`() {
        assertEquals(2, LayoutMath.computeWarmHiddenLimit(MemoryBudgetMode.AUTO, 3000L, false))
        assertEquals(2, LayoutMath.computeWarmHiddenLimit(MemoryBudgetMode.AUTO, 8000L, true))
        assertEquals(4, LayoutMath.computeWarmHiddenLimit(MemoryBudgetMode.AUTO, 4500L, false))
        assertEquals(7, LayoutMath.computeWarmHiddenLimit(MemoryBudgetMode.AUTO, 8000L, false))
        assertEquals(12, LayoutMath.computeWarmHiddenLimit(MemoryBudgetMode.AUTO, 12000L, false))
        assertEquals(3, LayoutMath.computeWarmHiddenLimit(MemoryBudgetMode.LOW, 16000L, false))
        assertEquals(Int.MAX_VALUE, LayoutMath.computeWarmHiddenLimit(MemoryBudgetMode.UNLIMITED, 4000L, false))
    }

    @Test
    fun `platform catalog includes all required AI platforms and supports lookup`() {
        val requiredIds = listOf("claude", "chatgpt", "gemini", "perplexity", "grok", "deepseek", "copilot", "mistral")
        requiredIds.forEach { id ->
            val found = PlatformCatalog.findById(id)
            assertNotNull("Missing required built-in platform: $id", found)
            assertEquals(AppCategory.AI, found!!.category)
            assertTrue(found.url.startsWith("https://"))
        }
        assertEquals("OA", PlatformCatalog.monogramForName("Open AI"))
        assertEquals("NO", PlatformCatalog.monogramForName("Notion"))
    }

    @Test
    fun `window layout pane counts match specifications`() {
        assertEquals(1, WorkspaceLayoutMode.SINGLE.paneCount)
        assertEquals(2, WorkspaceLayoutMode.SPLIT_2_VERTICAL.paneCount)
        assertEquals(2, WorkspaceLayoutMode.SPLIT_2_HORIZONTAL.paneCount)
        assertEquals(3, WorkspaceLayoutMode.SPLIT_3_TOP_WIDE.paneCount)
        assertEquals(3, WorkspaceLayoutMode.SPLIT_3_LEFT_WIDE.paneCount)
        assertEquals(3, WorkspaceLayoutMode.SPLIT_3_STACK.paneCount)
        assertEquals(4, WorkspaceLayoutMode.GRID_4.paneCount)
    }

    @Test
    fun `workspace window displayLabel handles optional account label`() {
        val base = WorkspaceWindow(
            id = "w1",
            title = "Claude",
            accountLabel = "Account 1",
            platformId = "claude",
            initialUrl = "https://claude.ai",
            currentUrl = "https://claude.ai",
            profileName = WorkspaceWindow.generateIsolatedProfileName(),
            sortOrder = 0,
            isPinned = false,
            accentColorHex = 0xFFD97757,
            userAgentMode = UserAgentMode.DEFAULT,
            customZoomPercent = 100,
            createdAt = 1L,
            lastActiveAt = 1L
        )
        assertEquals("Claude · Account 1", base.displayLabel)
        assertEquals("Claude", base.copy(accountLabel = "").displayLabel)
        assertEquals("claude.ai", base.safeHost)
    }

    @Test
    fun `freeform bounds codec roundtrips safely and clamps invalid coordinates`() {
        val original = mapOf(
            "w1" to FreeformWindowBounds(x = 0.1f, y = 0.2f, width = 0.6f, height = 0.5f, zIndex = 3, isMinimized = false),
            "w2" to FreeformWindowBounds(x = 0.3f, y = 0.4f, width = 0.5f, height = 0.4f, zIndex = 1, isMinimized = true)
        )
        val encoded = FreeformBoundsCodec.encode(original)
        val decoded = FreeformBoundsCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals(0.1f, decoded["w1"]!!.x, 0.001f)
        assertEquals(3, decoded["w1"]!!.zIndex)
        assertFalse(decoded["w1"]!!.isMinimized)
        assertTrue(decoded["w2"]!!.isMinimized)

        val clamped = FreeformWindowBounds(x = -5f, y = 99f, width = 0.02f, height = Float.NaN).clamped()
        assertEquals(FreeformWindowBounds.MIN_WIDTH, clamped.width, 0.001f)
        assertTrue(clamped.height >= FreeformWindowBounds.MIN_HEIGHT)
        assertTrue(clamped.y <= 1f)
        assertEquals(4, WorkspaceLayoutMode.FREEFORM.paneCount)
    }

    @Test
    fun `persistent window defaults keep accounts saved to home and open in stage`() {
        val w = WorkspaceWindow(
            id = "w_persist",
            title = "Claude",
            accountLabel = "Account 1",
            platformId = "claude",
            initialUrl = "https://claude.ai",
            currentUrl = "https://claude.ai",
            profileName = WorkspaceWindow.generateIsolatedProfileName(),
            sortOrder = 0,
            isPinned = false,
            accentColorHex = 0xFFFF5C28,
            userAgentMode = UserAgentMode.DEFAULT,
            customZoomPercent = 100,
            createdAt = 100L,
            lastActiveAt = 100L
        )
        assertFalse(w.hasSession)
        assertTrue(w.isSavedToHome)
        assertTrue(w.isOpenInStage)
        assertEquals("Claude – Account 1", w.shortcutDisplayName)
        assertEquals("Gemini", w.copy(title = "Gemini", accountLabel = "").shortcutDisplayName)
    }

    @Test
    fun `home shortcuts sort pinned first then signed-in then most recently active`() {
        fun sample(id: String, pinned: Boolean, signedIn: Boolean, lastActive: Long, order: Int) =
            WorkspaceWindow(
                id = id,
                title = "App $id",
                accountLabel = "Account",
                platformId = "claude",
                initialUrl = "https://claude.ai",
                currentUrl = "https://claude.ai",
                profileName = WorkspaceWindow.generateIsolatedProfileName(),
                sortOrder = order,
                isPinned = pinned,
                accentColorHex = 0xFFFF5C28,
                userAgentMode = UserAgentMode.DEFAULT,
                customZoomPercent = 100,
                createdAt = 1L,
                lastActiveAt = lastActive,
                hasSession = signedIn,
                isSavedToHome = true,
                isOpenInStage = false
            )

        val sorted = WorkspaceWindow.sortForHomeShortcuts(
            listOf(
                sample("idle_new", pinned = false, signedIn = false, lastActive = 900L, order = 0),
                sample("signed_old", pinned = false, signedIn = true, lastActive = 200L, order = 1),
                sample("signed_new", pinned = false, signedIn = true, lastActive = 800L, order = 2),
                sample("pinned_idle", pinned = true, signedIn = false, lastActive = 100L, order = 3),
                sample("pinned_signed", pinned = true, signedIn = true, lastActive = 50L, order = 4)
            )
        )
        assertEquals(
            listOf("pinned_signed", "pinned_idle", "signed_new", "signed_old", "idle_new"),
            sorted.map { it.id }
        )
    }

    @Test
    fun `normal windows stay strictly isolated from multi-account pool keying`() {
        val normal = WorkspaceWindow(
            id = "win_normal",
            title = "Claude",
            accountLabel = "Personal",
            platformId = "claude",
            initialUrl = "https://claude.ai",
            currentUrl = "https://claude.ai",
            profileName = WorkspaceWindow.generateIsolatedProfileName(),
            sortOrder = 0,
            isPinned = false,
            accentColorHex = 0xFFFF5C28,
            userAgentMode = UserAgentMode.DEFAULT,
            customZoomPercent = 100,
            createdAt = 1L,
            lastActiveAt = 1L
        )
        assertFalse(normal.isMultiAccountWindow)
        assertNull(normal.assignedAccountId)
        assertFalse(normal.isLocked)
        assertEquals("win_normal", normal.poolKeyForProfile())
        assertEquals("win_normal", normal.poolKeyForProfile("acct_should_ignore"))

        val multiA = normal.copy(
            id = "win_multi",
            isMultiAccountWindow = true,
            assignedAccountId = "acct_1"
        )
        val multiB = multiA.copy(assignedAccountId = "acct_2")
        assertEquals("win_multi__acct__acct_1", multiA.poolKeyForProfile())
        assertEquals("win_multi__acct__acct_2", multiB.poolKeyForProfile())
        assertNotEquals(multiA.poolKeyForProfile(), multiB.poolKeyForProfile())
    }
}
