package com.theadditya.hanky.ui.theme

import com.theadditya.hanky.ui.components.resolveLogo3DGradientColors
import com.theadditya.hanky.ui.components.resolveLogoGradientColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeResolutionTest {

    @Test
    fun lightPreferenceForcesLightRegardlessOfSystemTheme() {
        assertFalse(resolveDarkTheme("LIGHT", systemInDarkTheme = false))
        assertFalse(resolveDarkTheme("LIGHT", systemInDarkTheme = true))
        assertFalse(resolveDarkTheme("light", systemInDarkTheme = true))
    }

    @Test
    fun darkPreferenceForcesDarkRegardlessOfSystemTheme() {
        assertTrue(resolveDarkTheme("DARK", systemInDarkTheme = false))
        assertTrue(resolveDarkTheme("DARK", systemInDarkTheme = true))
        assertTrue(resolveDarkTheme("dark", systemInDarkTheme = false))
    }

    @Test
    fun systemOrUnknownPreferenceFollowsSystemTheme() {
        assertFalse(resolveDarkTheme("SYSTEM", systemInDarkTheme = false))
        assertTrue(resolveDarkTheme("SYSTEM", systemInDarkTheme = true))
        assertTrue(resolveDarkTheme("system", systemInDarkTheme = true))
        assertFalse(resolveDarkTheme("", systemInDarkTheme = false))
        assertTrue(resolveDarkTheme("", systemInDarkTheme = true))
    }

    @Test
    fun logoGradientUsesSecondaryPrimaryTertiaryForEveryPaletteInLightAndDark() {
        for (palette in ColorThemePalette.entries) {
            for (isDark in listOf(false, true)) {
                val colors = buildNeoThemeColors(isDark = isDark, palette = palette)
                val stops = resolveLogoGradientColors(colors)
                assertEquals(listOf(colors.secondary, colors.primary, colors.tertiary), stops)
                assertEquals(3, stops.distinct().size)
            }
        }
    }

    @Test
    fun logo3DGradientHasThreeDistinctStopsForEveryPaletteInLightAndDark() {
        for (palette in ColorThemePalette.entries) {
            for (isDark in listOf(false, true)) {
                val colors = buildNeoThemeColors(isDark = isDark, palette = palette)
                val stops = resolveLogo3DGradientColors(colors)
                assertEquals(3, stops.size)
                assertEquals(3, stops.distinct().size)
            }
        }
    }

    @Test
    fun fromIdResolvesAllSixPalettesWithFallback() {
        assertEquals(6, ColorThemePalette.entries.size)
        for (palette in ColorThemePalette.entries) {
            assertEquals(palette, ColorThemePalette.fromId(palette.id))
            assertEquals(palette, ColorThemePalette.fromId(palette.id.lowercase()))
        }
        assertEquals(ColorThemePalette.CRIMSON_EMBER, ColorThemePalette.fromId("UNKNOWN_THEME"))
    }

    @Test
    fun palettesProvideDistinctBackgroundSurfaceBorderAndCalmShadow() {
        for (isDark in listOf(false, true)) {
            val backgrounds = ColorThemePalette.entries.map {
                buildNeoThemeColors(isDark = isDark, palette = it).background
            }
            assertEquals(
                "Each theme must have its own distinct atmospheric background (isDark=$isDark)",
                ColorThemePalette.entries.size,
                backgrounds.distinct().size
            )

            for (palette in ColorThemePalette.entries) {
                val colors = buildNeoThemeColors(isDark = isDark, palette = palette)
                assertNotEquals(
                    "${palette.id} background and surface must remain distinct (isDark=$isDark)",
                    colors.background,
                    colors.surface
                )
                assertNotEquals(
                    "${palette.id} neoBorder and background must remain distinct (isDark=$isDark)",
                    colors.neoBorder,
                    colors.background
                )
                assertTrue(
                    "${palette.id} calm neoShadow should have balanced translucent alpha (isDark=$isDark)",
                    colors.neoShadow.alpha in 0.15f..0.40f
                )
                if (isDark) {
                    assertTrue(
                        "${palette.id} dark neoShadow must use light/white-tinted base so it is visible on dark background",
                        colors.neoShadow.red > 0.8f && colors.neoShadow.green > 0.8f && colors.neoShadow.blue > 0.8f
                    )
                }
                assertNotEquals(
                    "${palette.id} neoBorder and neoShadow must be distinct",
                    colors.neoBorder,
                    colors.neoShadow
                )
            }
        }
    }

    @Test
    fun allPalettesMeetStrictContrastForTextVisibility() {
        for (palette in ColorThemePalette.entries) {
            for (isDark in listOf(false, true)) {
                val colors = buildNeoThemeColors(isDark = isDark, palette = palette)
                val label = "${palette.id} (isDark=$isDark)"

                assertTrue(
                    "$label textPrimary vs background contrast too low",
                    wcagContrastRatio(colors.textPrimary, colors.background) >= 7.0f
                )
                assertTrue(
                    "$label textPrimary vs surface contrast too low",
                    wcagContrastRatio(colors.textPrimary, colors.surface) >= 7.0f
                )
                assertTrue(
                    "$label textPrimary vs cardBackground contrast too low",
                    wcagContrastRatio(colors.textPrimary, colors.cardBackground) >= 7.0f
                )
                assertTrue(
                    "$label textPrimary vs cardSelected contrast too low",
                    wcagContrastRatio(colors.textPrimary, colors.cardSelected) >= 7.0f
                )
                assertTrue(
                    "$label textSecondary vs surface contrast too low",
                    wcagContrastRatio(colors.textSecondary, colors.surface) >= 4.5f
                )
                assertTrue(
                    "$label textSecondary vs cardBackground contrast too low",
                    wcagContrastRatio(colors.textSecondary, colors.cardBackground) >= 4.5f
                )
                assertTrue(
                    "$label textSecondary vs cardSelected contrast too low",
                    wcagContrastRatio(colors.textSecondary, colors.cardSelected) >= 4.5f
                )
                assertTrue(
                    "$label onPrimary vs primary contrast too low",
                    wcagContrastRatio(colors.onPrimary, colors.primary) >= 4.5f
                )
                assertTrue(
                    "$label onSuccessTone vs successTone contrast too low",
                    wcagContrastRatio(colors.onSuccessTone, colors.successTone) >= 4.5f
                )
                assertTrue(
                    "$label onPenaltyRed vs penaltyRed contrast too low",
                    wcagContrastRatio(colors.onPenaltyRed, colors.penaltyRed) >= 4.5f
                )
                for (stop in colors.brandGradientColors) {
                    assertTrue(
                        "$label onGradient vs gradient stop contrast too low (${wcagContrastRatio(colors.onGradient, stop)})",
                        wcagContrastRatio(colors.onGradient, stop) >= 4.5f
                    )
                }
            }
        }
    }

    @Test
    fun fiveStepFontAndDisplayScaleBaselinesTarget85PercentFontAndEqualDisplayRatio() {
        assertEquals(5, FONT_SCALE_STEPS.size)
        assertEquals(5, DISPLAY_SCALE_STEPS.size)

        // Default center stops (STEP_2 / DEFAULT): ~85% font and 1.00f equal phone display ratio
        assertEquals(0.85f, resolveFontScaleMultiplier("STEP_2"), 0.0001f)
        assertEquals(0.85f, resolveFontScaleMultiplier("DEFAULT"), 0.0001f)
        assertEquals(1.00f, resolveDisplayScaleMultiplier("STEP_2"), 0.0001f)
        assertEquals(1.00f, resolveDisplayScaleMultiplier("unknown"), 0.0001f)

        // Strictly increasing across all 5 stops
        for (i in 0 until 4) {
            assertTrue(FONT_SCALE_STEPS[i] < FONT_SCALE_STEPS[i + 1])
            assertTrue(DISPLAY_SCALE_STEPS[i] < DISPLAY_SCALE_STEPS[i + 1])
        }

        // Legacy string preferences map deterministically
        assertEquals(FONT_SCALE_STEPS[1], resolveFontScaleMultiplier("SMALL"), 0.0001f)
        assertEquals(FONT_SCALE_STEPS[4], resolveFontScaleMultiplier("LARGE"), 0.0001f)
    }
}
