package com.theadditya.hanky.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.theadditya.hanky.HankyApplication
import kotlin.math.max
import kotlin.math.min

/**
 * Exposes Hanky's active scaled Density so standalone Android Dialogs and
 * ModalBottomSheets (which reset LocalDensity via ProvideAndroidCompositionLocals)
 * can re-apply both display-size and font-size scaling consistently.
 */
val LocalHankyDensity = staticCompositionLocalOf<Density?> { null }

/**
 * 5-step font scale presets centered at STEP_2 = 0.85f (~85% of default OS phone font).
 */
val FONT_SCALE_STEPS: FloatArray = floatArrayOf(0.75f, 0.80f, 0.85f, 0.95f, 1.05f)

/**
 * 5-step display ratio presets centered at STEP_2 = 1.00f (1:1 phone display ratio).
 */
val DISPLAY_SCALE_STEPS: FloatArray = floatArrayOf(0.88f, 0.94f, 1.00f, 1.06f, 1.12f)

fun resolveFontScaleStep(preference: String): Int {
    val norm = preference.trim().uppercase()
    if (norm.startsWith("STEP_")) {
        norm.removePrefix("STEP_").toIntOrNull()?.let { return it.coerceIn(0, 4) }
    }
    return when (norm) {
        "SMALL" -> 1
        "LARGE" -> 4
        else -> 2
    }
}

fun resolveDisplayScaleStep(preference: String): Int {
    val norm = preference.trim().uppercase()
    if (norm.startsWith("STEP_")) {
        norm.removePrefix("STEP_").toIntOrNull()?.let { return it.coerceIn(0, 4) }
    }
    return when (norm) {
        "SMALL" -> 1
        "LARGE" -> 4
        else -> 2
    }
}

fun resolveFontScaleMultiplier(preference: String): Float =
    FONT_SCALE_STEPS[resolveFontScaleStep(preference)]

fun resolveDisplayScaleMultiplier(preference: String): Float =
    DISPLAY_SCALE_STEPS[resolveDisplayScaleStep(preference)]

/**
 * Resolves whether dark mode should be active for the stored preference
 * ("LIGHT", "DARK", or "SYSTEM") and the current OS night-mode state.
 */
fun resolveDarkTheme(themeModePreference: String, systemInDarkTheme: Boolean): Boolean {
    return when (themeModePreference.uppercase()) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemInDarkTheme
    }
}

/**
 * Syncs Android system status and navigation bars with the resolved app theme.
 */
fun ComponentActivity.applySystemBarsTheme(isDark: Boolean) {
    val barStyle = if (isDark) {
        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
    } else {
        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
    }
    enableEdgeToEdge(
        statusBarStyle = barStyle,
        navigationBarStyle = barStyle
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Computes the WCAG 2.1 contrast ratio between two colors (1.0f to 21.0f).
 */
fun wcagContrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

private fun pickContrastingForeground(
    backgrounds: List<Color>,
    darkCandidate: Color,
    lightCandidate: Color = Color.White
): Color {
    val minDarkContrast = backgrounds.minOf { wcagContrastRatio(darkCandidate, it) }
    val minLightContrast = backgrounds.minOf { wcagContrastRatio(lightCandidate, it) }
    return if (minDarkContrast >= minLightContrast) darkCandidate else lightCandidate
}

/**
 * Builds the resolved NeoThemeColors synchronously in a single frame for the chosen
 * mode (Light / Dark) and Palette.
 */
fun buildNeoThemeColors(isDark: Boolean, palette: ColorThemePalette): NeoThemeColors {
    val surfaceTokens = if (isDark) palette.darkSurface else palette.lightSurface
    val primary = if (isDark) palette.primaryDark else palette.primaryLight
    val secondary = if (isDark) palette.secondaryDark else palette.secondaryLight
    val tertiary = if (isDark) palette.tertiaryDark else palette.tertiaryLight
    val successTone = if (isDark) palette.successToneDark else palette.successToneLight

    val darkInk = if (isDark) Color(0xFF101010) else surfaceTokens.textPrimary
    val onPrimary = pickContrastingForeground(listOf(primary), darkCandidate = darkInk)
    val gradientStops = listOf(secondary, primary, tertiary)
    val onGradient = pickContrastingForeground(gradientStops, darkCandidate = darkInk)
    val onSuccessTone = pickContrastingForeground(listOf(successTone), darkCandidate = darkInk)
    val onPenaltyRed = pickContrastingForeground(listOf(surfaceTokens.penaltyRed), darkCandidate = darkInk)
    val glowAlpha = if (isDark) palette.ambientGlowAlpha + 0.04f else palette.ambientGlowAlpha

    val logoGradientColors = if (isDark) palette.logoGradientDark else palette.logoGradientLight
    val glassSurface = surfaceTokens.surface.copy(alpha = if (isDark) 0.74f else 0.80f)
    val glassTint = primary.copy(alpha = if (isDark) 0.16f else 0.09f)
    val glassBorderHighlight = Color.White.copy(alpha = if (isDark) 0.24f else 0.72f)

    return NeoThemeColors(
        isDark = isDark,
        background = surfaceTokens.background,
        surface = surfaceTokens.surface,
        cardBackground = surfaceTokens.cardBackground,
        cardSelected = surfaceTokens.cardSelected,
        neoBorder = surfaceTokens.neoBorder,
        neoShadow = surfaceTokens.neoShadow,
        neoInset = surfaceTokens.neoInset,
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        onPrimary = onPrimary,
        onGradient = onGradient,
        onSuccessTone = onSuccessTone,
        onPenaltyRed = onPenaltyRed,
        textPrimary = surfaceTokens.textPrimary,
        textSecondary = surfaceTokens.textSecondary,
        textMuted = surfaceTokens.textMuted,
        divider = surfaceTokens.divider,
        penaltyRed = surfaceTokens.penaltyRed,
        successTone = successTone,
        ambientGlowColor = primary.copy(alpha = glowAlpha),
        glassSurface = glassSurface,
        glassTint = glassTint,
        glassBorderHighlight = glassBorderHighlight,
        logoGradientColors = logoGradientColors,
        brandGradientColors = gradientStops,
        brandGradient = Brush.horizontalGradient(gradientStops)
    )
}

@Composable
fun HankyTheme(content: @Composable () -> Unit) {
    val prefs = HankyApplication.instance.preferencesManager
    val themeModePreference by prefs.themeModeState.collectAsState()
    val colorThemePreference by prefs.colorThemeState.collectAsState()
    val fontScalePreference by prefs.fontScaleState.collectAsState()
    val displayScalePreference by prefs.displayScaleState.collectAsState()

    val systemDark = isSystemInDarkTheme()
    val isDark = resolveDarkTheme(themeModePreference, systemDark)

    val palette = remember(colorThemePreference) {
        ColorThemePalette.fromId(colorThemePreference)
    }
    val neoColors = remember(isDark, palette) {
        buildNeoThemeColors(isDark, palette)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val backgroundArgb = neoColors.background.toArgb()
        DisposableEffect(view, isDark, backgroundArgb) {
            val activity = view.context.findActivity()
            val window = activity?.window
            if (activity is ComponentActivity) {
                activity.applySystemBarsTheme(isDark)
            } else if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = AndroidColor.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = AndroidColor.TRANSPARENT
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
            window?.setBackgroundDrawable(ColorDrawable(backgroundArgb))
            onDispose {}
        }
    }

    val currentDensity = LocalDensity.current
    val customDensity = remember(
        currentDensity.density,
        currentDensity.fontScale,
        fontScalePreference,
        displayScalePreference
    ) {
        Density(
            density = currentDensity.density * resolveDisplayScaleMultiplier(displayScalePreference),
            fontScale = currentDensity.fontScale * resolveFontScaleMultiplier(fontScalePreference)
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
                onPrimary = neoColors.onPrimary,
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
                onPrimary = neoColors.onPrimary,
                onBackground = neoColors.textPrimary,
                onSurface = neoColors.textPrimary,
                outline = neoColors.neoBorder
            )
        }
    }

    CompositionLocalProvider(
        LocalHankyColors provides neoColors,
        LocalHankyDensity provides customDensity,
        LocalDensity provides customDensity
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = Typography,
            content = content
        )
    }
}
