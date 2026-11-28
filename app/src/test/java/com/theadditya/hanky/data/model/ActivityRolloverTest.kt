package com.theadditya.hanky.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityRolloverTest {

    @Test
    fun pastUncompletedTaskIsExpiredForNewDay() {
        val yesterdayTask = ActivityEntity(
            id = 1L,
            userId = 1L,
            title = "Read Paper",
            targetSeconds = 3600L,
            elapsedSeconds = 1200L,
            isCompleted = false,
            date = "2026-11-25",
            status = ActivityEntity.STATUS_PENDING
        )
        assertTrue(yesterdayTask.isExpiredForDate("2026-11-26"))
        assertFalse(yesterdayTask.isExpiredForDate("2026-11-25"))
    }

    @Test
    fun explicitIncompleteStatusRemainsExpiredEvenWithoutDateDiff() {
        val incompleteTask = ActivityEntity(
            id = 2L,
            userId = 1L,
            title = "Practice SQL",
            targetSeconds = 1800L,
            elapsedSeconds = 900L,
            isCompleted = false,
            date = "2026-11-26",
            status = ActivityEntity.STATUS_INCOMPLETE
        )
        assertTrue(incompleteTask.isIncomplete)
        assertTrue(incompleteTask.isExpiredForDate("2026-11-26"))
    }

    @Test
    fun completedPastTaskIsNotMarkedExpiredIncomplete() {
        val completedTask = ActivityEntity(
            id = 3L,
            userId = 1L,
            title = "Morning Run",
            targetSeconds = 1800L,
            elapsedSeconds = 1800L,
            isCompleted = true,
            date = "2026-11-25",
            status = ActivityEntity.STATUS_COMPLETED
        )
        assertFalse(completedTask.isIncomplete)
        assertFalse(completedTask.isExpiredForDate("2026-11-26"))
    }
}
