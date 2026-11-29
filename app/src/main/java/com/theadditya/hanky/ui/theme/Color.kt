package com.theadditya.hanky.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Full surface, border, shadow, and typography tokens for a single mode (Light or Dark)
 * of a calm atmospheric theme palette.
 */
@Immutable
data class ThemeSurfaceTokens(
    val background: Color,
    val surface: Color,
    val cardBackground: Color,
    val cardSelected: Color,
    val neoBorder: Color,
    val neoShadow: Color,
    val neoInset: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val penaltyRed: Color
)

/**
 * 6 Selectable Full-Atmosphere Color Palettes.
 * Provides harmonious surfaces, crisp text contrast, and vivid per-theme 3D logo gradients.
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
    val logoGradientLight: List<Color>,
    val logoGradientDark: List<Color>,
    val lightSurface: ThemeSurfaceTokens,
    val darkSurface: ThemeSurfaceTokens,
    val ambientGlowAlpha: Float = 0.08f,
    val previewColors: List<Color>
) {
    HANKY_ORCHID(
        id = "HANKY_ORCHID",
        displayName = "Velvet Plum",
        description = "Plum, Orchid & Rose",
        primaryLight = Color(0xFF7D2E6F),
        primaryDark = Color(0xFFE088CE),
        secondaryLight = Color(0xFF563E85),
        secondaryDark = Color(0xFFB398EB),
        tertiaryLight = Color(0xFF9C365D),
        tertiaryDark = Color(0xFFF08CAE),
        successToneLight = Color(0xFF1D4E89),
        successToneDark = Color(0xFF7CB7FF),
        logoGradientLight = listOf(Color(0xFF7C4DFF), Color(0xFFC82CFF), Color(0xFFFF14F0)),
        logoGradientDark = listOf(Color(0xFF9C7AFF), Color(0xFFDF66FF), Color(0xFFFF5EF4)),
        lightSurface = ThemeSurfaceTokens(
            background = Color(0xFFF9F1F7),
            surface = Color(0xFFFFFFFF),
            cardBackground = Color(0xFFFFFCFE),
            cardSelected = Color(0xFFF3E6F0),
            neoBorder = Color(0xFF422A3D),
            neoShadow = Color(0x363A1F34),
            neoInset = Color(0xFFEFE1EC),
            textPrimary = Color(0xFF1E101B),
            textSecondary = Color(0xFF553E50),
            textMuted = Color(0xFF7B6175),
            divider = Color(0xFFDFC9DA),
            penaltyRed = Color(0xFFBA1E31)
        ),
        darkSurface = ThemeSurfaceTokens(
            background = Color(0xFF120C14),
            surface = Color(0xFF1D1521),
            cardBackground = Color(0xFF241A29),
            cardSelected = Color(0xFF2E2034),
            neoBorder = Color(0xFF4D3856),
            neoShadow = Color(0x33F5E6FA),
            neoInset = Color(0xFF2D2033),
            textPrimary = Color(0xFFF7EEF8),
            textSecondary = Color(0xFFCBB5CE),
            textMuted = Color(0xFF9E85A3),
            divider = Color(0xFF3B2A42),
            penaltyRed = Color(0xFFFF7587)
        ),
        previewColors = listOf(Color(0xFF7D2E6F), Color(0xFF563E85), Color(0xFF9C365D))
    ),
    CYBER_INDIGO(
        id = "CYBER_INDIGO",
        displayName = "Cobalt Blueprint",
        description = "Cobalt, Cyan & Slate",
        primaryLight = Color(0xFF1E40C8),
        primaryDark = Color(0xFF78A2FF),
        secondaryLight = Color(0xFF0E5E7A),
        secondaryDark = Color(0xFF56D4F5),
        tertiaryLight = Color(0xFF4338CA),
        tertiaryDark = Color(0xFFA29BFF),
        successToneLight = Color(0xFF6B2D90),
        successToneDark = Color(0xFFD49EFF),
        logoGradientLight = listOf(Color(0xFF3B5BDB), Color(0xFF2B7FFF), Color(0xFF00C9FF)),
        logoGradientDark = listOf(Color(0xFF6B8AFF), Color(0xFF5CE1FF), Color(0xFF9F94FF)),
        lightSurface = ThemeSurfaceTokens(
            background = Color(0xFFEEF3FC),
            surface = Color(0xFFFFFFFF),
            cardBackground = Color(0xFFFAFBFD),
            cardSelected = Color(0xFFE3ECFA),
            neoBorder = Color(0xFF253556),
            neoShadow = Color(0x361A2C52),
            neoInset = Color(0xFFE1E9F7),
            textPrimary = Color(0xFF0E172B),
            textSecondary = Color(0xFF3E4D6B),
            textMuted = Color(0xFF5E6F90),
            divider = Color(0xFFC8D6EE),
            penaltyRed = Color(0xFFBF2430)
        ),
        darkSurface = ThemeSurfaceTokens(
            background = Color(0xFF0B101C),
            surface = Color(0xFF131B2E),
            cardBackground = Color(0xFF19243C),
            cardSelected = Color(0xFF202D4B),
            neoBorder = Color(0xFF31446E),
            neoShadow = Color(0x33E6F0FF),
            neoInset = Color(0xFF1F2D4A),
            textPrimary = Color(0xFFEEF4FF),
            textSecondary = Color(0xFFB3C4E6),
            textMuted = Color(0xFF8397BE),
            divider = Color(0xFF293B5E),
            penaltyRed = Color(0xFFFF7A85)
        ),
        previewColors = listOf(Color(0xFF1E40C8), Color(0xFF0E5E7A), Color(0xFF4338CA))
    ),
    SOLAR_AMBER(
        id = "SOLAR_AMBER",
        displayName = "Terracotta",
        description = "Clay, Ochre & Sand",
        primaryLight = Color(0xFFA93F14),
        primaryDark = Color(0xFFF58E5D),
        secondaryLight = Color(0xFF8C5308),
        secondaryDark = Color(0xFFF2B649),
        tertiaryLight = Color(0xFF8C2D23),
        tertiaryDark = Color(0xFFE87A6D),
        successToneLight = Color(0xFF2D4A7A),
        successToneDark = Color(0xFF8FB8FF),
        logoGradientLight = listOf(Color(0xFFD94826), Color(0xFFFF7833), Color(0xFFFFB733)),
        logoGradientDark = listOf(Color(0xFFFF7854), Color(0xFFFFA654), Color(0xFFFFD066)),
        lightSurface = ThemeSurfaceTokens(
            background = Color(0xFFFAF1E6),
            surface = Color(0xFFFFFDF9),
            cardBackground = Color(0xFFFFFBF5),
            cardSelected = Color(0xFFF4E6D5),
            neoBorder = Color(0xFF4A3122),
            neoShadow = Color(0x36472814),
            neoInset = Color(0xFFEFE1D0),
            textPrimary = Color(0xFF22140A),
            textSecondary = Color(0xFF5B4232),
            textMuted = Color(0xFF80634F),
            divider = Color(0xFFE0CCB4),
            penaltyRed = Color(0xFFB5221E)
        ),
        darkSurface = ThemeSurfaceTokens(
            background = Color(0xFF150F0B),
            surface = Color(0xFF211812),
            cardBackground = Color(0xFF291E16),
            cardSelected = Color(0xFF34261C),
            neoBorder = Color(0xFF523B2D),
            neoShadow = Color(0x33FAEDE0),
            neoInset = Color(0xFF32251B),
            textPrimary = Color(0xFFFAF1E6),
            textSecondary = Color(0xFFD5BEAA),
            textMuted = Color(0xFFA68D77),
            divider = Color(0xFF423023),
            penaltyRed = Color(0xFFFF7A70)
        ),
        previewColors = listOf(Color(0xFFA93F14), Color(0xFF8C5308), Color(0xFF8C2D23))
    ),
    MONOCHROME(
        id = "MONOCHROME",
        displayName = "Editorial Ink",
        description = "Newsprint & Obsidian",
        primaryLight = Color(0xFF141412),
        primaryDark = Color(0xFFECECE6),
        secondaryLight = Color(0xFF3E3E3A),
        secondaryDark = Color(0xFFB8B8B0),
        tertiaryLight = Color(0xFF5A5A54),
        tertiaryDark = Color(0xFFD4D4CC),
        successToneLight = Color(0xFF52524C),
        successToneDark = Color(0xFFAFAEA6),
        logoGradientLight = listOf(Color(0xFF232321), Color(0xFF62625C), Color(0xFFB3B3AA)),
        logoGradientDark = listOf(Color(0xFF919189), Color(0xFFD1D1C8), Color(0xFFFFFFFF)),
        lightSurface = ThemeSurfaceTokens(
            background = Color(0xFFF2F2EC),
            surface = Color(0xFFFFFFFF),
            cardBackground = Color(0xFFFCFCF8),
            cardSelected = Color(0xFFE8E8E1),
            neoBorder = Color(0xFF30302D),
            neoShadow = Color(0x301A1A18),
            neoInset = Color(0xFFE6E6DF),
            textPrimary = Color(0xFF111110),
            textSecondary = Color(0xFF4A4A45),
            textMuted = Color(0xFF6B6B64),
            divider = Color(0xFFD1D1C8),
            penaltyRed = Color(0xFFBA2121)
        ),
        darkSurface = ThemeSurfaceTokens(
            background = Color(0xFF0E0E0D),
            surface = Color(0xFF171716),
            cardBackground = Color(0xFF1F1F1D),
            cardSelected = Color(0xFF282825),
            neoBorder = Color(0xFF3F3F3B),
            neoShadow = Color(0x30F0F0EA),
            neoInset = Color(0xFF282825),
            textPrimary = Color(0xFFF4F4EE),
            textSecondary = Color(0xFFC2C2BA),
            textMuted = Color(0xFF94948C),
            divider = Color(0xFF343430),
            penaltyRed = Color(0xFFFF7575)
        ),
        ambientGlowAlpha = 0.06f,
        previewColors = listOf(Color(0xFF141412), Color(0xFF5A5A54), Color(0xFFEAEAE3))
    ),
    EMERALD_SAGE(
        id = "EMERALD_SAGE",
        displayName = "Botanical Pine",
        description = "Pine, Mint & Teal",
        primaryLight = Color(0xFF126847),
        primaryDark = Color(0xFF54E0A2),
        secondaryLight = Color(0xFF115E63),
        secondaryDark = Color(0xFF5AD4DA),
        tertiaryLight = Color(0xFF336639),
        tertiaryDark = Color(0xFF8CD991),
        successToneLight = Color(0xFF126847),
        successToneDark = Color(0xFF54E0A2),
        logoGradientLight = listOf(Color(0xFF0D9488), Color(0xFF10B981), Color(0xFF5CE6A0)),
        logoGradientDark = listOf(Color(0xFF2DD4BF), Color(0xFF4ADE80), Color(0xFF99F6E4)),
        lightSurface = ThemeSurfaceTokens(
            background = Color(0xFFEDF6F0),
            surface = Color(0xFFFFFFFF),
            cardBackground = Color(0xFFFAFDFA),
            cardSelected = Color(0xFFE1F0E6),
            neoBorder = Color(0xFF203D2E),
            neoShadow = Color(0x36143624),
            neoInset = Color(0xFFDFECE3),
            textPrimary = Color(0xFF0C2016),
            textSecondary = Color(0xFF375444),
            textMuted = Color(0xFF567564),
            divider = Color(0xFFC2DBCC),
            penaltyRed = Color(0xFFBA242E)
        ),
        darkSurface = ThemeSurfaceTokens(
            background = Color(0xFF091410),
            surface = Color(0xFF11211B),
            cardBackground = Color(0xFF172B23),
            cardSelected = Color(0xFF1E372D),
            neoBorder = Color(0xFF2A4D3E),
            neoShadow = Color(0x33E3F7EC),
            neoInset = Color(0xFF1D352B),
            textPrimary = Color(0xFFECF8F1),
            textSecondary = Color(0xFFB1D0BF),
            textMuted = Color(0xFF81A491),
            divider = Color(0xFF274539),
            penaltyRed = Color(0xFFFF7A85)
        ),
        previewColors = listOf(Color(0xFF126847), Color(0xFF115E63), Color(0xFF336639))
    ),
    CRIMSON_EMBER(
        id = "CRIMSON_EMBER",
        displayName = "Volcanic Ember",
        description = "Crimson, Coral & Wine",
        primaryLight = Color(0xFFA8202A),
        primaryDark = Color(0xFFFF7A83),
        secondaryLight = Color(0xFF9E3C1D),
        secondaryDark = Color(0xFFF7966F),
        tertiaryLight = Color(0xFF7D2441),
        tertiaryDark = Color(0xFFE87EA0),
        successToneLight = Color(0xFF8A5400),
        successToneDark = Color(0xFFF5C156),
        logoGradientLight = listOf(Color(0xFFC9184A), Color(0xFFFF4D5A), Color(0xFFFF8A65)),
        logoGradientDark = listOf(Color(0xFFFF4D79), Color(0xFFFF757F), Color(0xFFFFAB8F)),
        lightSurface = ThemeSurfaceTokens(
            background = Color(0xFFFBF0F0),
            surface = Color(0xFFFFFFFF),
            cardBackground = Color(0xFFFFFAFA),
            cardSelected = Color(0xFFF6E2E2),
            neoBorder = Color(0xFF4A252B),
            neoShadow = Color(0x3647181E),
            neoInset = Color(0xFFF2DFDF),
            textPrimary = Color(0xFF240E11),
            textSecondary = Color(0xFF5C393E),
            textMuted = Color(0xFF80595E),
            divider = Color(0xFFE5C4C6),
            penaltyRed = Color(0xFFAE1B28)
        ),
        darkSurface = ThemeSurfaceTokens(
            background = Color(0xFF160D0F),
            surface = Color(0xFF231417),
            cardBackground = Color(0xFF2C191D),
            cardSelected = Color(0xFF382025),
            neoBorder = Color(0xFF573239),
            neoShadow = Color(0x33FCE8EA),
            neoInset = Color(0xFF351F23),
            textPrimary = Color(0xFFFBEFEF),
            textSecondary = Color(0xFFD8B6B9),
            textMuted = Color(0xFFA88286),
            divider = Color(0xFF47292F),
            penaltyRed = Color(0xFFFF7A85)
        ),
        previewColors = listOf(Color(0xFFA8202A), Color(0xFF9E3C1D), Color(0xFF7D2441))
    );

    companion object {
        fun fromId(id: String): ColorThemePalette {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: CRIMSON_EMBER
        }
    }
}

/**
 * Shared 3D card elevation, bevel rim, and perspective tilt geometry tokens.
 */
object Card3DTokens {
    val BorderWidth = 1.dp
    val SubtleBorderWidth = 0.75.dp
    val CardElevation = 7.dp
    val PressedElevation = 2.dp
    val CompactElevation = 4.dp
    const val MaxTiltDegrees = 3.2f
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
    val onPrimary: Color,
    val onGradient: Color,
    val onSuccessTone: Color,
    val onPenaltyRed: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val penaltyRed: Color,
    val successTone: Color,
    val ambientGlowColor: Color,
    val glassSurface: Color,
    val glassTint: Color,
    val glassBorderHighlight: Color,
    val logoGradientColors: List<Color>,
    val brandGradientColors: List<Color>,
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

val OnNeoPrimary: Color
    @Composable get() = LocalHankyColors.current.onPrimary

val OnNeoGradient: Color
    @Composable get() = LocalHankyColors.current.onGradient

val OnAccentGreen: Color
    @Composable get() = LocalHankyColors.current.onSuccessTone

val OnAccentRed: Color
    @Composable get() = LocalHankyColors.current.onPenaltyRed

val NeoViolet: Color
    @Composable get() = LocalHankyColors.current.secondary

val NeoMagenta: Color
    @Composable get() = LocalHankyColors.current.primary

val NeoRose: Color
    @Composable get() = LocalHankyColors.current.tertiary

val AccentOrange: Color
    @Composable get() = LocalHankyColors.current.primary

val HankyIconTint: Color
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

val AmbientGlowColor: Color
    @Composable get() = LocalHankyColors.current.ambientGlowColor

val NeoGradientColors: List<Color>
    @Composable get() = LocalHankyColors.current.brandGradientColors

val NeoBrandGradient: Brush
    @Composable get() = LocalHankyColors.current.brandGradient
