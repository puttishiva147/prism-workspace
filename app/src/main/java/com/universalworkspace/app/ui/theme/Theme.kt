package com.universalworkspace.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalworkspace.app.data.ThemeMode

/**
 * PRISM (by STG) — "Anodized Instrument" Design System.
 *
 * Obsidian matte chassis, warm alabaster typography, milled hairline dividers,
 * and a single calibrated Signal Vermilion accent. Zero generic SaaS blue gradients.
 */
@Immutable
data class PrismPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceCard: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val dividerHandle: Color,
    val isDark: Boolean
)

private val DarkPalette = PrismPalette(
    background = Color(0xFF0C0C0B),      // Obsidian chassis
    surface = Color(0xFF131311),         // Anodized panel
    surfaceElevated = Color(0xFF1A1A17), // Machined tray
    surfaceCard = Color(0xFF20201C),     // Inset well
    border = Color(0xFF2C2B26),          // Milled hairline
    borderStrong = Color(0xFF43413A),    // Beveled edge
    textPrimary = Color(0xFFF4F1EA),     // Warm ivory
    textSecondary = Color(0xFFA6A297),   // Brushed stone
    textTertiary = Color(0xFF6E6B62),    // Etched pewter
    accent = Color(0xFFFF5C28),          // Signal vermilion
    accentSoft = Color(0x1FFF5C28),      // 12% vermilion wash
    onAccent = Color(0xFF0C0C0B),
    success = Color(0xFF86B87A),         // Oxidized sage
    warning = Color(0xFFD9A441),         // Warm brass
    danger = Color(0xFFE5484D),          // Crimson signal
    dividerHandle = Color(0xFF4E4C44),
    isDark = true
)

private val LightPalette = PrismPalette(
    background = Color(0xFFF3F1EB),      // Warm architectural paper
    surface = Color(0xFFFAF8F4),         // Cotton panel
    surfaceElevated = Color(0xFFFFFFFF), // Crisp sheet
    surfaceCard = Color(0xFFEBE8DF),     // Soft linen well
    border = Color(0xFFD8D4C9),          // Pencil rule
    borderStrong = Color(0xFFB8B3A5),    // Draftsman edge
    textPrimary = Color(0xFF141411),     // Carbon ink
    textSecondary = Color(0xFF56544D),   // Graphite ink
    textTertiary = Color(0xFF868277),    // Warm slate
    accent = Color(0xFFDF4617),          // Burnt vermilion
    accentSoft = Color(0x16DF4617),      // Soft vermilion wash
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF3E7A3F),         // Forest sage
    warning = Color(0xFFB37412),         // Aged ochre
    danger = Color(0xFFC92A2A),          // Editorial crimson
    dividerHandle = Color(0xFFBDB8AB),
    isDark = false
)

val LocalPrismPalette = staticCompositionLocalOf { DarkPalette }

private val DarkColorScheme = darkColorScheme(
    primary = DarkPalette.accent,
    onPrimary = DarkPalette.onAccent,
    secondary = DarkPalette.textPrimary,
    onSecondary = DarkPalette.background,
    tertiary = DarkPalette.success,
    background = DarkPalette.background,
    onBackground = DarkPalette.textPrimary,
    surface = DarkPalette.surface,
    onSurface = DarkPalette.textPrimary,
    surfaceVariant = DarkPalette.surfaceCard,
    onSurfaceVariant = DarkPalette.textSecondary,
    outline = DarkPalette.border,
    outlineVariant = DarkPalette.border,
    error = DarkPalette.danger
)

private val LightColorScheme = lightColorScheme(
    primary = LightPalette.accent,
    onPrimary = LightPalette.onAccent,
    secondary = LightPalette.textPrimary,
    onSecondary = LightPalette.surfaceElevated,
    tertiary = LightPalette.success,
    background = LightPalette.background,
    onBackground = LightPalette.textPrimary,
    surface = LightPalette.surface,
    onSurface = LightPalette.textPrimary,
    surfaceVariant = LightPalette.surfaceCard,
    onSurfaceVariant = LightPalette.textSecondary,
    outline = LightPalette.border,
    outlineVariant = LightPalette.border,
    error = LightPalette.danger
)

private val PrismShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

private val PrismTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.45).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.05).sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp
    )
)

object PrismRadius {
    val micro = 4.dp
    val control = 6.dp
    val panel = 8.dp
    val window = 10.dp
    val sheet = 12.dp
}

object PrismType {
    val monoMicro = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.8.sp
    )
    val monoIndex = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
    val sectionKicker = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.6.sp
    )
    val wordmark = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 18.sp,
        letterSpacing = 3.2.sp
    )
}

@Composable
fun PrismWorkspaceTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (isDark) DarkPalette else LightPalette
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalPrismPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PrismTypography,
            shapes = PrismShapes,
            content = content
        )
    }
}

object PrismTheme {
    val palette: PrismPalette
        @Composable get() = LocalPrismPalette.current
}
