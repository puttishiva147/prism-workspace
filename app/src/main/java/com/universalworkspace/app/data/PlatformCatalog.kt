package com.universalworkspace.app.data

object PlatformCatalog {
    val builtInPlatforms: List<PlatformSpec> = listOf(
        PlatformSpec(
            id = "claude",
            name = "Claude",
            url = "https://claude.ai",
            category = AppCategory.AI,
            accentColorHex = 0xFFD97757,
            monogram = "Cl",
            description = "Anthropic's AI assistant. Create separate windows for Work, Personal, and Client accounts.",
            compatibilityNote = "Email login works in isolated profiles. If Google Sign-In rejects embedded WebView, use Open in Browser."
        ),
        PlatformSpec(
            id = "chatgpt",
            name = "ChatGPT",
            url = "https://chatgpt.com",
            category = AppCategory.AI,
            accentColorHex = 0xFF10A37F,
            monogram = "GP",
            description = "OpenAI workspace with persistent independent cookies and conversation history per window.",
            compatibilityNote = "Supports email/password login inside isolated profiles. Google/Apple SSO may require external browser."
        ),
        PlatformSpec(
            id = "gemini",
            name = "Google Gemini",
            url = "https://gemini.google.com",
            category = AppCategory.AI,
            accentColorHex = 0xFFF4F1EA,
            monogram = "Ge",
            description = "Google's multimodal AI workspace.",
            compatibilityNote = "Google may block embedded WebView sign-in (disallowed_useragent). Standard browser fallback is available."
        ),
        PlatformSpec(
            id = "perplexity",
            name = "Perplexity",
            url = "https://www.perplexity.ai",
            category = AppCategory.AI,
            accentColorHex = 0xFF22B8CF,
            monogram = "Px",
            description = "AI-powered answer engine with citations and threaded research.",
            compatibilityNote = "Works smoothly with email magic-link login and isolated sessions."
        ),
        PlatformSpec(
            id = "grok",
            name = "Grok",
            url = "https://grok.com",
            category = AppCategory.AI,
            accentColorHex = 0xFFE2E8F0,
            monogram = "Gr",
            description = "xAI conversational workspace.",
            compatibilityNote = "Runs in a dedicated isolated Chromium profile with full JS support."
        ),
        PlatformSpec(
            id = "deepseek",
            name = "DeepSeek",
            url = "https://chat.deepseek.com",
            category = AppCategory.AI,
            accentColorHex = 0xFF4D6BFE,
            monogram = "DS",
            description = "DeepSeek reasoning and coding chat interface.",
            compatibilityNote = "Email/phone sign-in and streaming responses work inside isolated profiles."
        ),
        PlatformSpec(
            id = "copilot",
            name = "Microsoft Copilot",
            url = "https://copilot.microsoft.com",
            category = AppCategory.AI,
            accentColorHex = 0xFF38BDF8,
            monogram = "Co",
            description = "Microsoft's AI companion for research, drafting, and image generation.",
            compatibilityNote = "Microsoft account login supported inside isolated storage; passkeys may require system browser."
        ),
        PlatformSpec(
            id = "mistral",
            name = "Mistral Le Chat",
            url = "https://chat.mistral.ai",
            category = AppCategory.AI,
            accentColorHex = 0xFFF97316,
            monogram = "Mi",
            description = "Mistral AI's fast European assistant workspace.",
            compatibilityNote = "Supports isolated sessions and file uploads where permitted."
        ),
        PlatformSpec(
            id = "notion",
            name = "Notion",
            url = "https://www.notion.so",
            category = AppCategory.PRODUCTIVITY,
            accentColorHex = 0xFF94A3B8,
            monogram = "No",
            description = "Connected notes, wikis, and project workspaces.",
            compatibilityNote = "Desktop Site mode is recommended for multi-column boards."
        ),
        PlatformSpec(
            id = "github",
            name = "GitHub",
            url = "https://github.com",
            category = AppCategory.PRODUCTIVITY,
            accentColorHex = 0xFF9A9689,
            monogram = "GH",
            description = "Repositories, pull requests, and issue triage side-by-side with AI assistants.",
            compatibilityNote = "Full code review support; passkeys may require system browser."
        ),
        PlatformSpec(
            id = "linear",
            name = "Linear",
            url = "https://linear.app",
            category = AppCategory.PRODUCTIVITY,
            accentColorHex = 0xFF818CF8,
            monogram = "Li",
            description = "Fast issue tracking and roadmap workspace.",
            compatibilityNote = "Email login supported inside isolated profile."
        ),
        PlatformSpec(
            id = "slack",
            name = "Slack Web",
            url = "https://app.slack.com",
            category = AppCategory.PRODUCTIVITY,
            accentColorHex = 0xFFE01E5A,
            monogram = "Sl",
            description = "Run multiple team Slack workspaces simultaneously with isolated cookies.",
            compatibilityNote = "Desktop Site mode gives the fullest channel layout."
        ),
        PlatformSpec(
            id = "figma",
            name = "Figma",
            url = "https://www.figma.com",
            category = AppCategory.PRODUCTIVITY,
            accentColorHex = 0xFFF24E1E,
            monogram = "Fg",
            description = "Collaborative design files and comments.",
            compatibilityNote = "Heavy WebGL canvases use more RAM; best on high-memory devices."
        ),
        PlatformSpec(
            id = "wikipedia",
            name = "Wikipedia",
            url = "https://en.wikipedia.org",
            category = AppCategory.PRODUCTIVITY,
            accentColorHex = 0xFF64748B,
            monogram = "Wi",
            description = "Open encyclopedia — great for quick split-screen verification and testing.",
            compatibilityNote = "Lightweight and fully compatible."
        )
    )

    val customColorPalette: List<Long> = listOf(
        0xFFFF5C28, // Signal Vermilion
        0xFFD9A441, // Warm Brass
        0xFF86B87A, // Oxidized Sage
        0xFFF4F1EA, // Warm Ivory
        0xFFC97B63, // Terracotta Clay
        0xFF7B9095, // Brushed Steel
        0xFF9F8672, // Raw Umber
        0xFFE5484D, // Crimson Signal
        0xFF9A9689, // Anodized Stone
        0xFF5A5851  // Charcoal Pewter
    )

    fun findById(id: String, customPlatforms: List<PlatformSpec> = emptyList()): PlatformSpec? {
        return builtInPlatforms.firstOrNull { it.id == id }
            ?: customPlatforms.firstOrNull { it.id == id }
    }

    fun monogramForName(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "WB"
        }
    }
}
