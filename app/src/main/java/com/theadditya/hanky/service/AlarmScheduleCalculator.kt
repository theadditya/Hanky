package com.theadditya.hanky.service

import com.theadditya.hanky.util.ActiveHoursCalculator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure JVM scheduling & snooze math for the morning wake-up alarm.
 */
object AlarmScheduleCalculator {

    const val ALL_DAYS_MASK = 0b1111111
    const val WEEKDAYS_MASK = 0b0111110 // Mon..Fri (bits 1..5)
    const val WEEKENDS_MASK = 0b1000001 // Sun (bit 0) + Sat (bit 6)

    fun dayBitForCalendarDay(calendarDayOfWeek: Int): Int {
        val index = (calendarDayOfWeek - Calendar.SUNDAY).coerceIn(0, 6)
        return 1 shl index
    }

    fun isDayEnabled(activeDaysMask: Int, calendarDayOfWeek: Int): Boolean {
        return (activeDaysMask and dayBitForCalendarDay(calendarDayOfWeek)) != 0
    }

    fun toggleDay(activeDaysMask: Int, calendarDayOfWeek: Int): Int {
        return (activeDaysMask xor dayBitForCalendarDay(calendarDayOfWeek)) and ALL_DAYS_MASK
    }

    fun formatDateKey(cal: Calendar): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = cal.timeZone
        }
        return fmt.format(cal.time)
    }

    /**
     * Returns the next trigger timestamp (epoch ms) strictly after [nowMillis] matching
     * [activeDaysMask] and excluding [skippedDateStr] (yyyy-MM-dd), or null if no days are enabled.
     */
    fun nextWakeTriggerMillis(
        nowMillis: Long,
        wakeHour: Int,
        wakeMinute: Int,
        activeDaysMask: Int,
        skippedDateStr: String? = null,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        if ((activeDaysMask and ALL_DAYS_MASK) == 0) return null

        for (dayOffset in 0..14) {
            val candidate = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, wakeHour.coerceIn(0, 23))
                set(Calendar.MINUTE, wakeMinute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.timeInMillis <= nowMillis) continue
            if (!isDayEnabled(activeDaysMask, candidate.get(Calendar.DAY_OF_WEEK))) continue
            if (!skippedDateStr.isNullOrBlank() && formatDateKey(candidate) == skippedDateStr) continue
            return candidate.timeInMillis
        }
        return null
    }

    fun canSnooze(currentSnoozeCount: Int, maxSnoozes: Int): Boolean {
        return when {
            maxSnoozes == 0 -> false
            maxSnoozes < 0 -> true
            else -> currentSnoozeCount < maxSnoozes
        }
    }

    fun nextSnoozeTriggerMillis(nowMillis: Long, snoozeMinutes: Int): Long {
        val mins = snoozeMinutes.coerceIn(1, 30)
        return nowMillis + mins * 60_000L
    }

    fun formatTimeUntil(deltaMillis: Long): String {
        if (deltaMillis <= 0L) return "now"
        val totalMinutes = ((deltaMillis + 59_999L) / 60_000L).coerceAtLeast(1L)
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val mins = totalMinutes % 60L
        return when {
            days > 0L -> "${days}d ${hours}h"
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun formatShortDayAndTime(
        triggerAtMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = triggerAtMillis }
        val dayFmt = SimpleDateFormat("EEE", Locale.US).apply { this.timeZone = timeZone }
        val timeText = ActiveHoursCalculator.formatTime(
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
        return "${dayFmt.format(cal.time)} $timeText"
    }
}
