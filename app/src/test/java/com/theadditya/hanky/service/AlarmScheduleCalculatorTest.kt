package com.theadditya.hanky.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AlarmScheduleCalculatorTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun nextWakeTriggerSchedulesSameDayWhenTimeIsInFuture() {
        // Sunday Nov 29, 2026 05:30 UTC -> wake at 06:00 same day
        val now = utcMillis(2026, Calendar.NOVEMBER, 29, 5, 30)
        val trigger = AlarmScheduleCalculator.nextWakeTriggerMillis(
            nowMillis = now,
            wakeHour = 6,
            wakeMinute = 0,
            activeDaysMask = AlarmScheduleCalculator.ALL_DAYS_MASK,
            skippedDateStr = null,
            timeZone = utc
        )
        assertEquals(utcMillis(2026, Calendar.NOVEMBER, 29, 6, 0), trigger)
    }

    @Test
    fun nextWakeTriggerRollsToNextActiveWeekdaySkippingWeekends() {
        // Friday Nov 27, 2026 07:00 UTC (after 06:00 wake) with Mon..Fri only -> Monday Nov 30, 2026 06:00 UTC
        val now = utcMillis(2026, Calendar.NOVEMBER, 27, 7, 0)
        val trigger = AlarmScheduleCalculator.nextWakeTriggerMillis(
            nowMillis = now,
            wakeHour = 6,
            wakeMinute = 0,
            activeDaysMask = AlarmScheduleCalculator.WEEKDAYS_MASK,
            skippedDateStr = null,
            timeZone = utc
        )
        assertEquals(utcMillis(2026, Calendar.NOVEMBER, 30, 6, 0), trigger)
    }

    @Test
    fun nextWakeTriggerSkipsDesignatedSkipDate() {
        val now = utcMillis(2026, Calendar.NOVEMBER, 29, 5, 30)
        val trigger = AlarmScheduleCalculator.nextWakeTriggerMillis(
            nowMillis = now,
            wakeHour = 6,
            wakeMinute = 0,
            activeDaysMask = AlarmScheduleCalculator.ALL_DAYS_MASK,
            skippedDateStr = "2026-11-29",
            timeZone = utc
        )
        assertEquals(utcMillis(2026, Calendar.NOVEMBER, 30, 6, 0), trigger)
    }

    @Test
    fun nextWakeTriggerReturnsNullWhenNoDaysSelected() {
        val now = utcMillis(2026, Calendar.NOVEMBER, 29, 5, 30)
        assertNull(
            AlarmScheduleCalculator.nextWakeTriggerMillis(
                nowMillis = now,
                wakeHour = 6,
                wakeMinute = 0,
                activeDaysMask = 0,
                timeZone = utc
            )
        )
    }

    @Test
    fun canSnoozeRespectsDisabledFiniteAndUnlimitedLimits() {
        assertFalse(AlarmScheduleCalculator.canSnooze(currentSnoozeCount = 0, maxSnoozes = 0))
        assertTrue(AlarmScheduleCalculator.canSnooze(currentSnoozeCount = 0, maxSnoozes = 3))
        assertTrue(AlarmScheduleCalculator.canSnooze(currentSnoozeCount = 2, maxSnoozes = 3))
        assertFalse(AlarmScheduleCalculator.canSnooze(currentSnoozeCount = 3, maxSnoozes = 3))
        assertTrue(AlarmScheduleCalculator.canSnooze(currentSnoozeCount = 25, maxSnoozes = -1))
    }

    @Test
    fun snoozeTriggerAndTimeUntilFormattingWorkAccurately() {
        val now = utcMillis(2026, Calendar.NOVEMBER, 29, 6, 0)
        val snoozeAt = AlarmScheduleCalculator.nextSnoozeTriggerMillis(now, 10)
        assertEquals(now + 10 * 60_000L, snoozeAt)
        assertEquals("10m", AlarmScheduleCalculator.formatTimeUntil(10 * 60_000L))
        assertEquals("7h 15m", AlarmScheduleCalculator.formatTimeUntil((7 * 60 + 15) * 60_000L))
        assertNotNull(AlarmScheduleCalculator.formatShortDayAndTime(snoozeAt, utc))
    }
}
