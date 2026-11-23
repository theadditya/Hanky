package com.theadditya.hanky.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
            background = Color(0xFF13111E),       // Comfortable Midnight Obsidian / Slate canvas (eye-friendly, zero glare, high contrast for boxes)
            surface = Color(0xFF1C192C),          // Elevated dark slate surface
            cardBackground = Color(0xFF221E36),   // Distinct Neo card surface (strong contrast step from background)
            cardSelected = Color(0xFF312B4C),
            neoBorder = Color(0xFF7665A2),        // Punchy, crisp high-contrast Neo-Brutalist border (pops sharply)
            neoShadow = shadow,                   // Punchy theme-harmonized solid block shadow (pops visibly in dark mode!)
            neoInset = Color(0xFF100E1A),         // Recessed input container
            primary = primary,
            secondary = secondary,
            tertiary = tertiary,
            textPrimary = Color(0xFFF9F8FD),      // Cloud pearl white (glare-free)
            textSecondary = Color(0xFFB4ACCE),    // Muted lavender slate
            textMuted = Color(0xFF7F769C),
            divider = Color(0xFF312B47),
            penaltyRed = Color(0xFFF87171),       // Soft coral rose
            successTone = successTone,
            brandGradient = Brush.horizontalGradient(listOf(secondary, primary, tertiary))
        )
    } else {
        // Neo-Brutalist Light Mode (Warm Ecru/Stone inspired by hanky_light-Theme_UI_idea.png)
        NeoThemeColors(
            isDark = false,
            background = Color(0xFFF5F0E8),       // Warm paper/stone ecru (0 glare)
            surface = Color(0xFFFFFFFF),          // Crisp white
            cardBackground = Color(0xFFFFFFFF),   // Crisp white with 2dp border & block shadow
            cardSelected = Color(0xFFECE5DA),
            neoBorder = Color(0xFF1A1824),        // Bold, crisp 2dp neo-brutalist border
            neoShadow = shadow,                   // Solid block shadow (no blur)
            neoInset = Color(0xFFEBE5DB),         // Recessed / debossed container
            primary = primary,
            secondary = secondary,
            tertiary = tertiary,
            textPrimary = Color(0xFF14121C),      // Deep charcoal black
            textSecondary = Color(0xFF5E576B),    // Stone slate
            textMuted = Color(0xFF8C849B),
            divider = Color(0xFFE2DCD2),
            penaltyRed = Color(0xFFEF4444),
            successTone = successTone,
            brandGradient = Brush.horizontalGradient(listOf(secondary, primary, tertiary))
        )
    }
}

/**
 * Smoothly animates color changes across theme switches (Light/Dark and Palette changes).
 */
@Composable
fun animatedNeoColors(target: NeoThemeColors): NeoThemeColors {
    val animSpec = tween<Color>(durationMillis = 350)
    val background by animateColorAsState(target.background, animSpec, label = "bg")
    val surface by animateColorAsState(target.surface, animSpec, label = "surface")
    val cardBackground by animateColorAsState(target.cardBackground, animSpec, label = "cardBg")
    val cardSelected by animateColorAsState(target.cardSelected, animSpec, label = "cardSel")
    val neoBorder by animateColorAsState(target.neoBorder, animSpec, label = "border")
    val neoShadow by animateColorAsState(target.neoShadow, animSpec, label = "shadow")
    val neoInset by animateColorAsState(target.neoInset, animSpec, label = "inset")
    val primary by animateColorAsState(target.primary, animSpec, label = "primary")
    val secondary by animateColorAsState(target.secondary, animSpec, label = "secondary")
    val tertiary by animateColorAsState(target.tertiary, animSpec, label = "tertiary")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "textP")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "textS")
    val textMuted by animateColorAsState(target.textMuted, animSpec, label = "textM")
    val divider by animateColorAsState(target.divider, animSpec, label = "div")
    val penaltyRed by animateColorAsState(target.penaltyRed, animSpec, label = "red")
    val successTone by animateColorAsState(target.successTone, animSpec, label = "success")

    return NeoThemeColors(
        isDark = target.isDark,
        background = background,
        surface = surface,
        cardBackground = cardBackground,
        cardSelected = cardSelected,
        neoBorder = neoBorder,
        neoShadow = neoShadow,
        neoInset = neoInset,
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        divider = divider,
        penaltyRed = penaltyRed,
        successTone = successTone,
        brandGradient = Brush.horizontalGradient(listOf(secondary, primary, tertiary))
    )
}

@Composable
fun HankyTheme(content: @Composable () -> Unit) {
    val prefs = HankyApplication.instance.preferencesManager
    val themeModePreference by prefs.themeMode.collectAsState(initial = "LIGHT")
    val colorThemePreference by prefs.colorTheme.collectAsState(initial = "HANKY_ORCHID")
    val fontScalePreference by prefs.fontScale.collectAsState(initial = "DEFAULT")

    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeModePreference.uppercase()) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemDark
    }

    val palette = ColorThemePalette.fromId(colorThemePreference)
    val targetNeoColors = buildNeoThemeColors(isDark, palette)
    val neoColors = animatedNeoColors(targetNeoColors)

    val currentDensity = LocalDensity.current
    val fontMultiplier = when (fontScalePreference.uppercase()) {
        "SMALL" -> 0.88f
        "LARGE" -> 1.15f
        else -> 1.0f
    }
    val customDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * fontMultiplier
    )

    val materialColorScheme = if (isDark) {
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
