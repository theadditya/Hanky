package com.theadditya.hanky.util

import java.util.Calendar

/**
 * Accurate, logical calculator for remaining active working hours and bedtime tracking in the day.
 *
 * Logic:
 * A 24-hour day consists of a Sleep Schedule (Bedtime) and an Active Waking Schedule.
 * With configured bedtime (e.g. 12:00 AM / 00:00) and wake time (e.g. 6:00 AM / 06:00):
 * - During bedtime / sleep schedule: hourly reminders & notifications are completely OFF.
 * - At the end of bedtime (wake time): morning wake-up alarm fires.
 * - During active waking hours: remaining hours count down directly until bedtime.
 */
object ActiveHoursCalculator {

    data class ActiveHoursResult(
        val remainingHours: Float,
        val isSleepTime: Boolean,
        val displayText: String,
        val shortDisplayText: String,
        val sleepDurationMinutes: Int = 0,
        val formattedBedtime: String = "",
        val formattedWakeTime: String = ""
    )

    /**
     * Checks if a given time (in hour and minute) falls within the bedtime window.
     * Fully handles midnight crossover (e.g., 11:00 PM to 7:00 AM) and same-day sleep (e.g., 12:00 AM to 6:00 AM).
     */
    fun isWithinBedtime(
        nowHour: Int, nowMinute: Int,
        bedHour: Int, bedMinute: Int,
        wakeHour: Int, wakeMinute: Int
    ): Boolean {
        val nowMin = nowHour * 60 + nowMinute
        val bedMin = bedHour * 60 + bedMinute
        val wakeMin = wakeHour * 60 + wakeMinute

        return if (bedMin < wakeMin) {
            // E.g. Bedtime 0:00 (12 AM) to Wake 6:00 (6 AM)
            nowMin in bedMin until wakeMin
        } else if (bedMin > wakeMin) {
            // E.g. Bedtime 23:00 (11 PM) to Wake 7:00 (7 AM)
            nowMin >= bedMin || nowMin < wakeMin
        } else {
            false
        }
    }

    /**
     * Formats 24h hour and minute into a clean 12h AM/PM string (e.g., 12:00 AM, 6:30 AM, 11:00 PM).
     */
    fun formatTime(hour: Int, minute: Int): String {
        val h = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val m = "%02d".format(minute)
        val amPm = if (hour < 12) "AM" else "PM"
        return "$h:$m $amPm"
    }

    /**
     * Calculates sleep duration in minutes between bedtime and wake time.
     */
    fun calculateSleepDurationMinutes(
        bedHour: Int, bedMinute: Int,
        wakeHour: Int, wakeMinute: Int
    ): Int {
        val bedMin = bedHour * 60 + bedMinute
        val wakeMin = wakeHour * 60 + wakeMinute
        return if (wakeMin >= bedMin) {
            wakeMin - bedMin
        } else {
            (1440 - bedMin) + wakeMin
        }
    }

    /**
     * Real-time calculation using hour and minute precision.
     */
    fun calculate(
        wakeHour: Int = 6,
        wakeMinute: Int = 0,
        bedtimeHour: Int = 0,
        bedtimeMinute: Int = 0
    ): ActiveHoursResult {
        val cal = Calendar.getInstance()
        val currentHour = cal.get(Calendar.HOUR_OF_DAY)
        val currentMinute = cal.get(Calendar.MINUTE)

        val isSleepTime = isWithinBedtime(
            currentHour, currentMinute,
            bedtimeHour, bedtimeMinute,
            wakeHour, wakeMinute
        )

        val sleepDurationMin = calculateSleepDurationMinutes(bedtimeHour, bedtimeMinute, wakeHour, wakeMinute)
        val formattedBed = formatTime(bedtimeHour, bedtimeMinute)
        val formattedWake = formatTime(wakeHour, wakeMinute)

        val nowMin = currentHour * 60 + currentMinute
        val bedMin = bedtimeHour * 60 + bedtimeMinute

        val remainingMinutesBeforeBed: Int = if (isSleepTime) {
            0
        } else {
            if (bedMin >= nowMin) {
                bedMin - nowMin
            } else {
                (1440 - nowMin) + bedMin
            }
        }

        val remainingHours = remainingMinutesBeforeBed / 60f

        return if (isSleepTime) {
            ActiveHoursResult(
                remainingHours = 0f,
                isSleepTime = true,
                displayText = "Bedtime in Progress (Alarm at $formattedWake)",
                shortDisplayText = "Bedtime Active",
                sleepDurationMinutes = sleepDurationMin,
                formattedBedtime = formattedBed,
                formattedWakeTime = formattedWake
            )
        } else {
            val remH = remainingMinutesBeforeBed / 60
            val remM = remainingMinutesBeforeBed % 60
            val timeStr = if (remH > 0) "${remH}h ${remM}m" else "${remM}m"
            ActiveHoursResult(
                remainingHours = remainingHours,
                isSleepTime = false,
                displayText = "$timeStr left before bedtime ($formattedBed)",
                shortDisplayText = "Active: %.1fh left".format(remainingHours),
                sleepDurationMinutes = sleepDurationMin,
                formattedBedtime = formattedBed,
                formattedWakeTime = formattedWake
            )
        }
    }

    /**
     * Backward-compatible overload for legacy hour-only callers.
     */
    fun calculate(wakeHour: Int, bedtimeHour: Int): ActiveHoursResult {
        return calculate(
            wakeHour = wakeHour,
            wakeMinute = 0,
            bedtimeHour = bedtimeHour,
            bedtimeMinute = 0
        )
    }
}
