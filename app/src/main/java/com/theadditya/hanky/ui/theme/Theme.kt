package com.theadditya.hanky.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.theadditya.hanky.HankyApplication

/**
 * Builds the resolved NeoThemeColors for the chosen mode (Light / Dark) and Palette.
 */
fun buildNeoThemeColors(isDark: Boolean, palette: ColorThemePalette): NeoThemeColors {
    val primary = if (isDark) palette.primaryDark else palette.primaryLight
    val secondary = if (isDark) palette.secondaryDark else palette.secondaryLight
    val tertiary = if (isDark) palette.tertiaryDark else palette.tertiaryLight
    val successTone = if (isDark) palette.successToneDark else palette.successToneLight
    val shadow = if (isDark) palette.shadowDark else palette.shadowLight

    return if (isDark) {
        NeoThemeColors(
            isDark = true,
            background = Color(0xFF13111E),
            surface = Color(0xFF1C192C),
            cardBackground = Color(0xFF221E36),
            cardSelected = Color(0xFF312B4C),
            neoBorder = Color(0xFF7665A2),
            neoShadow = shadow,
            neoInset = Color(0xFF100E1A),
            primary = primary,
            secondary = secondary,
            tertiary = tertiary,
            textPrimary = Color(0xFFF9F8FD),
            textSecondary = Color(0xFFB4ACCE),
            textMuted = Color(0xFF7F769C),
            divider = Color(0xFF312B47),
            penaltyRed = Color(0xFFF87171),
            successTone = successTone,
            brandGradient = Brush.horizontalGradient(listOf(secondary, primary, tertiary))
        )
    } else {
        NeoThemeColors(
            isDark = false,
            background = Color(0xFFF5F0E8),
            surface = Color(0xFFFFFFFF),
            cardBackground = Color(0xFFFFFFFF),
            cardSelected = Color(0xFFECE5DA),
            neoBorder = Color(0xFF1A1824),
            neoShadow = shadow,
            neoInset = Color(0xFFEBE5DB),
            primary = primary,
            secondary = secondary,
            tertiary = tertiary,
            textPrimary = Color(0xFF14121C),
            textSecondary = Color(0xFF5E576B),
            textMuted = Color(0xFF8C849B),
            divider = Color(0xFFE2DCD2),
            penaltyRed = Color(0xFFEF4444),
            successTone = successTone,
            brandGradient = Brush.horizontalGradient(listOf(secondary, primary, tertiary))
        )
    }
}

@Composable
fun HankyTheme(content: @Composable () -> Unit) {
    val prefs = HankyApplication.instance.preferencesManager
    val themeModePreference by prefs.themeModeState.collectAsState()
    val colorThemePreference by prefs.colorThemeState.collectAsState()
    val fontScalePreference by prefs.fontScaleState.collectAsState()

    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeModePreference.uppercase()) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemDark
    }

    val palette = remember(colorThemePreference) {
        ColorThemePalette.fromId(colorThemePreference)
    }
    val neoColors = remember(isDark, palette) {
        buildNeoThemeColors(isDark, palette)
    }

    val currentDensity = LocalDensity.current
    val customDensity = remember(currentDensity.density, currentDensity.fontScale, fontScalePreference) {
        val fontMultiplier = when (fontScalePreference.uppercase()) {
            "SMALL" -> 0.88f
            "LARGE" -> 1.15f
            else -> 1.0f
        }
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * fontMultiplier
        )
    }

    val materialColorScheme = remember(isDark, neoColors) {
        if (isDark) {
            darkColorScheme(
                primary = neoColors.primary,
                secondary = neoColors.secondary,
                tertiary = neoColors.tertiary,
                background = neoColors.background,
                surface = neoColors.surface,
                surfaceVariant = neoColors.cardBackground,
                error = neoColors.penaltyRed,
                onPrimary = neoColors.textPrimary,
                onBackground = neoColors.textPrimary,
                onSurface = neoColors.textPrimary,
                outline = neoColors.neoBorder
            )
        } else {
            lightColorScheme(
                primary = neoColors.primary,
                secondary = neoColors.secondary,
                tertiary = neoColors.tertiary,
                background = neoColors.background,
                surface = neoColors.surface,
                surfaceVariant = neoColors.cardBackground,
                error = neoColors.penaltyRed,
                onPrimary = Color.White,
                onBackground = neoColors.textPrimary,
                onSurface = neoColors.textPrimary,
                outline = neoColors.neoBorder
            )
        }
    }

    CompositionLocalProvider(
        LocalHankyColors provides neoColors,
        LocalDensity provides customDensity
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = Typography,
            content = content
        )
    }
}
