package com.theadditya.hanky.service

import com.theadditya.hanky.R
import com.theadditya.hanky.ui.theme.ColorThemePalette
import com.theadditya.hanky.ui.theme.LauncherIconManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmMathChallengeTest {

    @Test
    fun generatedProblemsValidateExactAnswersAndRejectIncorrectOnes() {
        for (seed in 0L..50L) {
            val prompt = AlarmMathChallenge.generate(seed)
            assertTrue("Expected positive answer for ${prompt.displayText}", prompt.answer > 0)
            assertTrue(AlarmMathChallenge.isCorrect(prompt, " ${prompt.answer} "))
            assertFalse(AlarmMathChallenge.isCorrect(prompt, "${prompt.answer + 1}"))
            assertFalse(AlarmMathChallenge.isCorrect(prompt, ""))
            assertFalse(AlarmMathChallenge.isCorrect(prompt, "abc"))
        }
    }

    @Test
    fun allPalettesMapToDistinctLauncherAliasesWithVolcanicEmberDefault() {
        val aliases = ColorThemePalette.entries.map { LauncherIconManager.aliasClassNameFor(it.id) }
        assertEquals(ColorThemePalette.entries.size, aliases.distinct().size)
        assertEquals(
            "com.theadditya.hanky.LauncherVolcanicEmber",
            LauncherIconManager.aliasClassNameFor("UNKNOWN_ID")
        )
    }

    @Test
    fun allPalettesMapToDistinctThemeDrawableLogosWithVolcanicEmberDefault() {
        val drawables = ColorThemePalette.entries.map { LauncherIconManager.themeLogoDrawableRes(it.id) }
        assertEquals(ColorThemePalette.entries.size, drawables.distinct().size)
        assertEquals(
            R.drawable.ic_launcher_foreground_volcanic_ember,
            LauncherIconManager.themeLogoDrawableRes("UNKNOWN_ID")
        )
    }
}
