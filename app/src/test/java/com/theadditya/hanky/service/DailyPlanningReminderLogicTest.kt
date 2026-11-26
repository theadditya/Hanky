package com.theadditya.hanky.service

import com.theadditya.hanky.util.ActiveHoursCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DailyPlanningReminderLogicTest {

    @Test
    fun computeSlotMinutesStaysInsideWakingHours() {
        val (morningMin, eveningMin) = DailyPlanningReminderManager.computeSlotMinutes(
            wakeHour = 6,
            wakeMinute = 0,
            bedHour = 0,
            bedMinute = 0
        )
        assertEquals(8 * 60, morningMin)
        assertEquals(20 * 60, eveningMin)

        val (lateMorning, lateEvening) = DailyPlanningReminderManager.computeSlotMinutes(
            wakeHour = 7,
            wakeMinute = 0,
            bedHour = 23,
            bedMinute = 0
        )
        assertFalse(
            ActiveHoursCalculator.isWithinBedtime(
                lateMorning / 60, lateMorning % 60, 23, 0, 7, 0
            )
        )
        assertFalse(
            ActiveHoursCalculator.isWithinBedtime(
                lateEvening / 60, lateEvening % 60, 23, 0, 7, 0
            )
        )
    }

    @Test
    fun selectNextSlotEnforcesMaxTwoPerDay() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 25, 7, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val slot0 = DailyPlanningReminderManager.selectNextSlot(
            nowMillis = cal.timeInMillis,
            wakeHour = 6,
            wakeMinute = 0,
            bedHour = 0,
            bedMinute = 0,
            sentTodayCount = 0,
            sentMask = 0
        )
        assertEquals(0, slot0.slotIndex)
        assertTrue(slot0.triggerAtMillis > cal.timeInMillis)

        // After morning slot sent, next should be evening slot (index 1)
        val midday = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 25, 13, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val slot1 = DailyPlanningReminderManager.selectNextSlot(
            nowMillis = midday.timeInMillis,
            wakeHour = 6,
            wakeMinute = 0,
            bedHour = 0,
            bedMinute = 0,
            sentTodayCount = 1,
            sentMask = 1
        )
        assertEquals(1, slot1.slotIndex)

        // Once 2 reminders have been sent today, next slot moves to tomorrow morning
        val afterTwo = DailyPlanningReminderManager.selectNextSlot(
            nowMillis = midday.timeInMillis,
            wakeHour = 6,
            wakeMinute = 0,
            bedHour = 0,
            bedMinute = 0,
            sentTodayCount = 2,
            sentMask = 3
        )
        assertEquals(0, afterTwo.slotIndex)
        val nextDayCal = Calendar.getInstance().apply { timeInMillis = afterTwo.triggerAtMillis }
        assertEquals(26, nextDayCal.get(Calendar.DAY_OF_MONTH))
    }
}
