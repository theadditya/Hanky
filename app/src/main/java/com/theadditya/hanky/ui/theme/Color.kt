package com.theadditya.hanky.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 6 Selectable Neo-Brutalist Color Themes.
 */
enum class ColorThemePalette(
    val id: String,
    val displayName: String,
    val description: String,
    val primaryLight: Color,
    val primaryDark: Color,
    val secondaryLight: Color,
    val secondaryDark: Color,
    val tertiaryLight: Color,
    val tertiaryDark: Color,
    val successToneLight: Color,
    val successToneDark: Color,
    val shadowLight: Color = Color(0xFF1A1824),
    val shadowDark: Color,
    val previewColors: List<Color>
) {
    HANKY_ORCHID(
        id = "HANKY_ORCHID",
        displayName = "Hanky Orchid",
        description = "Violet & Orchid",
        primaryLight = Color(0xFFAC289E),
        primaryDark = Color(0xFFC757B8),
        secondaryLight = Color(0xFF754FD9),
        secondaryDark = Color(0xFF8E75E8),
        tertiaryLight = Color(0xFFC9378C),
        tertiaryDark = Color(0xFFDB6EA8),
        successToneLight = Color(0xFFB85D4B), // Warm Champagne Rose Bronze
        successToneDark = Color(0xFFE8A99B),  // Soft Champagne Rose Gold (harmonizes with orchid, no harsh amber or green)
        shadowLight = Color(0xFF1A1824),
        shadowDark = Color(0xFF4C3B72),       // Rich high-contrast solid violet-slate block shadow
        previewColors = listOf(Color(0xFF8E75E8), Color(0xFFC757B8), Color(0xFFE8A99B))
    ),
    CYBER_INDIGO(
        id = "CYBER_INDIGO",
        displayName = "Cyber Indigo",
        description = "Indigo & Cyan",
        primaryLight = Color(0xFF4F46E5),
        primaryDark = Color(0xFF6366F1),
        secondaryLight = Color(0xFF0284C7),
        secondaryDark = Color(0xFF38BDF8),
        tertiaryLight = Color(0xFF7C3AED),
        tertiaryDark = Color(0xFFA78BFA),
        successToneLight = Color(0xFF0284C7),
        successToneDark = Color(0xFF38BDF8),
        shadowLight = Color(0xFF1A1824),
        shadowDark = Color(0xFF223E6E),       // Deep electric indigo block shadow
        previewColors = listOf(Color(0xFF4F46E5), Color(0xFF6366F1), Color(0xFF38BDF8))
    ),
    SOLAR_AMBER(
        id = "SOLAR_AMBER",
        displayName = "Solar Ember",
        description = "Amber & Gold",
        primaryLight = Color(0xFFD97706),
        primaryDark = Color(0xFFF59E0B),
        secondaryLight = Color(0xFFEA580C),
        secondaryDark = Color(0xFFFB923C),
        tertiaryLight = Color(0xFFB45309),
        tertiaryDark = Color(0xFFFBBF24),
        successToneLight = Color(0xFFEA580C),
        successToneDark = Color(0xFFFBBF24),
        shadowLight = Color(0xFF1A1824),
        shadowDark = Color(0xFF5A3314),       // Warm deep ember block shadow
        previewColors = listOf(Color(0xFFEA580C), Color(0xFFF59E0B), Color(0xFFFBBF24))
    ),
    MONOCHROME(
        id = "MONOCHROME",
        displayName = "Monochrome",
        description = "Charcoal & Platinum",
        primaryLight = Color(0xFF18181B),
        primaryDark = Color(0xFFE4E4E7),
        secondaryLight = Color(0xFF3F3F46),
        secondaryDark = Color(0xFFA1A1AA),
        tertiaryLight = Color(0xFF71717A),
        tertiaryDark = Color(0xFFD4D4D8),
        successToneLight = Color(0xFF18181B),
        successToneDark = Color(0xFFE4E4E7),
        shadowLight = Color(0xFF18181B),
        shadowDark = Color(0xFF454556),       // Crisp platinum-charcoal block shadow
        previewColors = listOf(Color(0xFF18181B), Color(0xFF71717A), Color(0xFFE4E4E7))
    ),
    EMERALD_SAGE(
        id = "EMERALD_SAGE",
        displayName = "Emerald Sage",
        description = "Sage & Mint",
        primaryLight = Color(0xFF0D9488),
        primaryDark = Color(0xFF14B8A6),
        secondaryLight = Color(0xFF059669),
        secondaryDark = Color(0xFF10B981),
        tertiaryLight = Color(0xFF047857),
        tertiaryDark = Color(0xFF34D399),
        successToneLight = Color(0xFF0D9488),
        successToneDark = Color(0xFF34D399),
        shadowLight = Color(0xFF1A1824),
        shadowDark = Color(0xFF1B473A),       // Deep pine emerald block shadow
        previewColors = listOf(Color(0xFF059669), Color(0xFF14B8A6), Color(0xFF34D399))
    ),
    CRIMSON_EMBER(
        id = "CRIMSON_EMBER",
        displayName = "Crimson Ember",
        description = "Crimson & Coral",
        primaryLight = Color(0xFFDC2626),
        primaryDark = Color(0xFFF87171),
        secondaryLight = Color(0xFFEA580C),
        secondaryDark = Color(0xFFFB923C),
        tertiaryLight = Color(0xFFBE123C),
        tertiaryDark = Color(0xFFFB7185),
        successToneLight = Color(0xFF059669),
        successToneDark = Color(0xFF34D399),
        shadowLight = Color(0xFF1A1824),
        shadowDark = Color(0xFF5A1C24),       // Deep crimson block shadow
        previewColors = listOf(Color(0xFFDC2626), Color(0xFFEA580C), Color(0xFFFB7185))
    );

    companion object {
        fun fromId(id: String): ColorThemePalette {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: HANKY_ORCHID
        }
    }
}

/**
 * Resolved dynamic theme color state for the active mode & palette.
 */
@Immutable
data class NeoThemeColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val cardBackground: Color,
    val cardSelected: Color,
    val neoBorder: Color,
    val neoShadow: Color,
    val neoInset: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val penaltyRed: Color,
    val successTone: Color,
    val brandGradient: Brush
)

val LocalHankyColors = compositionLocalOf<NeoThemeColors> {
    error("LocalHankyColors not provided. Ensure HankyTheme wraps the content hierarchy.")
}

// =========================================================================
// Reactive Dynamic Properties for Entire App
// Automatically adapt to Light / Dark Mode and Selected Color Theme!
// =========================================================================

val DarkBackground: Color
    @Composable get() = LocalHankyColors.current.background

val SurfaceDark: Color
    @Composable get() = LocalHankyColors.current.surface

val CardBackground: Color
    @Composable get() = LocalHankyColors.current.cardBackground

val NeoInset: Color
    @Composable get() = LocalHankyColors.current.neoInset

val NeoBorder: Color
    @Composable get() = LocalHankyColors.current.neoBorder

val NeoShadow: Color
    @Composable get() = LocalHankyColors.current.neoShadow

val NeoPrimary: Color
    @Composable get() = LocalHankyColors.current.primary

val NeoSecondary: Color
    @Composable get() = LocalHankyColors.current.secondary

val NeoViolet: Color
    @Composable get() = LocalHankyColors.current.secondary

val NeoMagenta: Color
    @Composable get() = LocalHankyColors.current.primary

val NeoRose: Color
    @Composable get() = LocalHankyColors.current.tertiary

val AccentOrange: Color
    @Composable get() = LocalHankyColors.current.primary

val AccentGreen: Color
    @Composable get() = LocalHankyColors.current.successTone

val AccentRed: Color
    @Composable get() = LocalHankyColors.current.penaltyRed

val AccentBlue: Color
    @Composable get() = LocalHankyColors.current.secondary

val TextPrimary: Color
    @Composable get() = LocalHankyColors.current.textPrimary

val TextSecondary: Color
    @Composable get() = LocalHankyColors.current.textSecondary

val TextMuted: Color
    @Composable get() = LocalHankyColors.current.textMuted

val DividerColor: Color
    @Composable get() = LocalHankyColors.current.divider

val NeoBrandGradient: Brush
    @Composable get() = LocalHankyColors.current.brandGradient
