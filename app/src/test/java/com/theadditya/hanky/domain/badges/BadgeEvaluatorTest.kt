package com.theadditya.hanky.domain.badges

import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.model.BadgeEntity
import com.theadditya.hanky.data.model.DailyRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BadgeEvaluatorTest {

    @Test
    fun emptyOrDayOneHistoryDoesNotFalseTriggerImprovementBadges() {
        val today = "2026-11-28"
        val act = ActivityEntity(
            id = 1L,
            userId = 1L,
            title = "Setup",
            targetSeconds = 3600L,
            elapsedSeconds = 3600L,
            isCompleted = true,
            date = today,
            status = ActivityEntity.STATUS_COMPLETED
        )
        val result = BadgeEvaluator.evaluate(
            BadgeEvaluationInput(
                todayDate = today,
                nowMillis = 10_000_000L,
                dailyRecords = emptyList(),
                activities = listOf(act),
                currentStreak = 1,
                longestStreak = 1
            )
        )

        val unlockedIds = result.statuses.filter { it.isUnlocked }.map { it.definition.id }.toSet()
        assertTrue(unlockedIds.contains("first_task"))
        assertFalse(unlockedIds.contains("wow_growth_25"))
        assertFalse(unlockedIds.contains("wow_double"))
        assertFalse(unlockedIds.contains("new_peak_day"))
        assertFalse(unlockedIds.contains("comeback_streak"))
    }

    @Test
    fun preExistingDatabaseHistoryRetroactivelyUnlocksStreaksHoursOfflineAndPeak() {
        val today = LocalDate.of(2026, 11, 28)
        val records = mutableListOf<DailyRecordEntity>()
        val activities = mutableListOf<ActivityEntity>()

        // 8 consecutive maintained days ending today (1.5h on days 0..6, 3.5h on day 7 = new peak!)
        for (offset in 7 downTo 0) {
            val d = today.minusDays(offset.toLong())
            val dStr = d.toString()
            val secs = if (offset == 0) 3 * 3600L + 1800L else 5400L // 1.5h * 7 + 3.5h = 14h total!
            records += DailyRecordEntity(
                date = dStr,
                userId = 1L,
                totalTargetSeconds = secs,
                totalElapsedSeconds = secs,
                isStreakMaintained = true,
                activityCount = 2
            )
            // 2 completed offline tasks on two days = 10+ total offline across 5 days + 3 others
            activities += ActivityEntity(
                id = (100 - offset * 2).toLong(),
                userId = 1L,
                title = "Deep Block $offset A",
                targetSeconds = secs / 2,
                elapsedSeconds = secs / 2,
                isCompleted = true,
                requiresOffline = true,
                date = dStr,
                status = ActivityEntity.STATUS_COMPLETED
            )
            activities += ActivityEntity(
                id = (100 - offset * 2 + 1).toLong(),
                userId = 1L,
                title = "Deep Block $offset B",
                targetSeconds = secs / 2,
                elapsedSeconds = secs / 2,
                isCompleted = true,
                requiresOffline = offset >= 3, // total offline = 8 + 5 = 13 >= 10
                date = dStr,
                status = ActivityEntity.STATUS_COMPLETED
            )
        }

        val result = BadgeEvaluator.evaluate(
            BadgeEvaluationInput(
                todayDate = today.toString(),
                nowMillis = 99_999_999L,
                dailyRecords = records,
                activities = activities,
                currentStreak = 8,
                longestStreak = 8
            )
        )

        val unlockedIds = result.statuses.filter { it.isUnlocked }.map { it.definition.id }.toSet()
        assertTrue(unlockedIds.contains("first_task"))
        assertTrue(unlockedIds.contains("streak_3"))
        assertTrue(unlockedIds.contains("streak_7"))
        assertFalse(unlockedIds.contains("streak_14"))
        assertTrue(unlockedIds.contains("hours_10"))
        assertFalse(unlockedIds.contains("hours_50"))
        assertTrue(unlockedIds.contains("offline_10"))
        assertTrue(unlockedIds.contains("new_peak_day"))
        assertTrue(unlockedIds.contains("zero_penalty_week"))
    }

    @Test
    fun comebackBadgeRequiresBrokenDayFollowedByThreeMaintainedDays() {
        val today = LocalDate.of(2026, 11, 28)
        val records = listOf(
            DailyRecordEntity(today.minusDays(5).toString(), 1L, 3600, 3600, isStreakMaintained = true, activityCount = 1),
            DailyRecordEntity(today.minusDays(4).toString(), 1L, 3600, 3600, isStreakMaintained = true, activityCount = 1),
            DailyRecordEntity(today.minusDays(3).toString(), 1L, 3600, 600, isStreakMaintained = false, activityCount = 1),
            DailyRecordEntity(today.minusDays(2).toString(), 1L, 3600, 3600, isStreakMaintained = true, activityCount = 1),
            DailyRecordEntity(today.minusDays(1).toString(), 1L, 3600, 3600, isStreakMaintained = true, activityCount = 1),
            DailyRecordEntity(today.toString(), 1L, 3600, 3600, isStreakMaintained = true, activityCount = 1)
        )
        val result = BadgeEvaluator.evaluate(
            BadgeEvaluationInput(
                todayDate = today.toString(),
                nowMillis = 5_000_000L,
                dailyRecords = records,
                activities = emptyList(),
                currentStreak = 3,
                longestStreak = 3
            )
        )

        val comeback = result.statuses.first { it.definition.id == "comeback_streak" }
        assertTrue(comeback.isUnlocked)
    }

    @Test
    fun weekOverWeekGrowthAndPenaltyCleanWeekAreEvaluatedAccurately() {
        val today = LocalDate.of(2026, 11, 28)
        val records = mutableListOf<DailyRecordEntity>()
        val activities = mutableListOf<ActivityEntity>()

        // Previous 7 days (days 13..7 ago): 3h total cleanly
        for (d in 13 downTo 7) {
            val dateStr = today.minusDays(d.toLong()).toString()
            val sec = if (d in 13 downTo 11) 3600L else 0L
            if (sec > 0) {
                records += DailyRecordEntity(dateStr, 1L, sec, sec, true, 1)
                activities += ActivityEntity(
                    id = d.toLong(),
                    userId = 1L,
                    title = "Prev $d",
                    targetSeconds = sec,
                    elapsedSeconds = sec,
                    penaltySeconds = 1800L, // had penalty previously
                    isCompleted = true,
                    date = dateStr,
                    status = ActivityEntity.STATUS_COMPLETED
                )
            }
        }
        // Current 7 days (days 6..0 ago): 5 active days * 1.5h = 7.5h (2.5x!), 0 penalties!
        for (d in 6 downTo 2) {
            val dateStr = today.minusDays(d.toLong()).toString()
            val sec = 5400L
            records += DailyRecordEntity(dateStr, 1L, sec, sec, true, 1)
            activities += ActivityEntity(
                id = (100 + d).toLong(),
                userId = 1L,
                title = "Curr $d",
                targetSeconds = sec,
                elapsedSeconds = sec,
                penaltySeconds = 0L,
                isCompleted = true,
                date = dateStr,
                status = ActivityEntity.STATUS_COMPLETED
            )
        }

        val result = BadgeEvaluator.evaluate(
            BadgeEvaluationInput(
                todayDate = today.toString(),
                dailyRecords = records,
                activities = activities,
                currentStreak = 0,
                longestStreak = 3
            )
        )

        val unlockedIds = result.statuses.filter { it.isUnlocked }.map { it.definition.id }.toSet()
        assertTrue(unlockedIds.contains("wow_growth_25"))
        assertTrue(unlockedIds.contains("wow_double"))
        assertTrue(unlockedIds.contains("zero_penalty_week"))
    }

    @Test
    fun sortForRecentRowPutsLatestUnlockedBadgeFirstAndPreservesMonotonicUnlocks() {
        val existing = mapOf(
            "first_task" to BadgeEntity(1L, "first_task", unlockedAt = 1000L, snapshotText = "Old", isSeen = true),
            "wow_growth_25" to BadgeEntity(1L, "wow_growth_25", unlockedAt = 9000L, snapshotText = "+35% vs prior 7d", isSeen = false)
        )

        // Even with empty current history, previously persisted unlocks stay unlocked monotonically
        val result = BadgeEvaluator.evaluate(
            BadgeEvaluationInput(
                todayDate = "2026-11-28",
                dailyRecords = emptyList(),
                activities = emptyList(),
                currentStreak = 0,
                longestStreak = 0,
                existingUnlocked = existing
            )
        )

        val ordered = BadgeEvaluator.sortForRecentRow(result.statuses)
        assertEquals("wow_growth_25", ordered[0].definition.id)
        assertEquals("first_task", ordered[1].definition.id)
        assertTrue(ordered[0].isUnlocked)
        assertFalse(ordered[0].isSeen)
        assertEquals("+35% vs prior 7d", ordered[0].snapshotText)
        assertEquals(0, result.newlyUnlocked.size)
    }
}
