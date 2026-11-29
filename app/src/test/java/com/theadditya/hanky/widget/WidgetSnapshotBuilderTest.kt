package com.theadditya.hanky.widget

import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.service.FocusForegroundService
import com.theadditya.hanky.ui.theme.ColorThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSnapshotBuilderTest {

    @Test
    fun widgetThemeResolverGeneratesDistinctColorsAcrossPalettesAndModes() {
        val seenLightPrimary = mutableSetOf<Int>()
        for (palette in ColorThemePalette.entries) {
            val light = WidgetThemeResolver.resolve("LIGHT", palette.id, systemDarkTheme = true)
            val dark = WidgetThemeResolver.resolve("DARK", palette.id, systemDarkTheme = false)
            assertFalse(light.isDark)
            assertTrue(dark.isDark)
            assertNotEquals(light.background, dark.background)
            assertNotEquals(light.background, light.textPrimary)
            assertNotEquals(dark.background, dark.textPrimary)
            assertTrue(light.gradientColors.size >= 2)
            seenLightPrimary += light.primary
        }
        assertEquals(ColorThemePalette.entries.size, seenLightPrimary.size)
    }

    @Test
    fun signedOutSnapshotPromptsSignInWithOpenAction() {
        val snap = WidgetSnapshotBuilder.build(
            isLoggedIn = false,
            streakDays = 9,
            activeHoursLabel = "Active: 8.0h left",
            tasks = emptyList(),
            focusState = FocusForegroundService.FocusState.Idle
        )
        assertFalse(snap.isLoggedIn)
        assertEquals(WidgetPrimaryAction.SIGN_IN, snap.actionType)
        assertEquals("Open", snap.actionButtonLabel)
    }

    @Test
    fun runningTaskShowsLiveCountdownPauseActionAndCappedUpNextList() {
        val tasks = (1L..5L).map { id ->
            ActivityEntity(
                id = id,
                userId = 1L,
                title = "Task $id",
                targetSeconds = 3600L,
                elapsedSeconds = if (id == 1L) 1800L else 0L,
                date = "2026-11-28",
                requiresOffline = (id % 2L == 0L)
            )
        }
        val running = FocusForegroundService.FocusState.Running(
            activityId = 1L,
            title = "Task 1",
            elapsedSeconds = 3600L,
            remainingSeconds = 0L,
            penaltySeconds = 0L,
            isPaused = false,
            isEligibleToFinish = true
        )
        val snapFinish = WidgetSnapshotBuilder.build(
            isLoggedIn = true,
            streakDays = 5,
            activeHoursLabel = "Active: 6.5h left",
            tasks = tasks,
            focusState = running
        )
        assertEquals(WidgetPrimaryAction.VIEW_FOCUS, snapFinish.actionType)
        assertEquals("Finish", snapFinish.actionButtonLabel)
        assertEquals(3, snapFinish.upNextTasks.size)

        val liveRunning = running.copy(elapsedSeconds = 2400L, remainingSeconds = 1200L, isEligibleToFinish = false)
        val snapLive = WidgetSnapshotBuilder.build(
            isLoggedIn = true,
            streakDays = 5,
            activeHoursLabel = "Active: 6.5h left",
            tasks = tasks,
            focusState = liveRunning
        )
        assertTrue(snapLive.isRunningLive)
        assertEquals(WidgetPrimaryAction.PAUSE_FOCUS, snapLive.actionType)
        assertEquals("Pause", snapLive.actionButtonLabel)
        assertEquals(3, snapLive.upNextTasks.size)
        assertFalse(snapLive.upNextTasks.any { it.id == 1L })
    }

    @Test
    fun idleCompletedAllAnd80PercentGoalStatusHandledAccurately() {
        val tasks = listOf(
            ActivityEntity(
                id = 10L,
                userId = 1L,
                title = "Architecture",
                targetSeconds = 3600L,
                elapsedSeconds = 3600L,
                isCompleted = true,
                date = "2026-11-28",
                status = ActivityEntity.STATUS_COMPLETED
            ),
            ActivityEntity(
                id = 11L,
                userId = 1L,
                title = "Code Review",
                targetSeconds = 1200L,
                elapsedSeconds = 600L,
                isCompleted = false,
                date = "2026-11-28",
                requiresOffline = true
            )
        )
        val idleSnap = WidgetSnapshotBuilder.build(
            isLoggedIn = true,
            streakDays = 4,
            activeHoursLabel = "Active: 4.0h left",
            tasks = tasks,
            focusState = FocusForegroundService.FocusState.Idle
        )
        assertEquals(11L, idleSnap.primaryActivityId)
        assertEquals(WidgetPrimaryAction.START_TASK, idleSnap.actionType)
        assertTrue(idleSnap.isGoalMet) // 4200 / 4800 = 87% >= 80%
        assertEquals(0, idleSnap.upNextTasks.size)
    }
}
