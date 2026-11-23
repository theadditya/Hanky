package com.theadditya.hanky.util

import java.util.Calendar

/**
 * Accurate, logical calculator for remaining active working hours in the day.
 *
 * Logic:
 * A 24-hour day consists of a Sleep Schedule and an Active Waking Schedule.
 * With configured wake hour (e.g. 7 AM) and bedtime (e.g. 11 PM / 23:00):
 * During active waking hours, remaining hours count down directly until bedtime.
 * During bedtime / sleep schedule, 0h remain and status is "Sleep Time".
 */
object ActiveHoursCalculator {

    data class ActiveHoursResult(
        val remainingHours: Float,
        val isSleepTime: Boolean,
        val displayText: String,
        val shortDisplayText: String
    )

    fun calculate(wakeHour: Int = 7, bedtimeHour: Int = 23): ActiveHoursResult {
        val cal = Calendar.getInstance()
        val currentHour = cal.get(Calendar.HOUR_OF_DAY)
        val currentMinute = cal.get(Calendar.MINUTE)
        val nowDecimal = currentHour + (currentMinute / 60f)

        val isSleepTime: Boolean
        val remainingHours: Float

        if (bedtimeHour > wakeHour) {
            // Standard schedule (e.g. wake at 7:00 AM, sleep at 11:00 PM)
            isSleepTime = nowDecimal < wakeHour || nowDecimal >= bedtimeHour
            remainingHours = if (isSleepTime) 0f else (bedtimeHour - nowDecimal).coerceAtLeast(0f)
        } else {
            // Overnight sleep schedule (e.g. wake at 2:00 PM, sleep at 4:00 AM)
            isSleepTime = nowDecimal >= bedtimeHour && nowDecimal < wakeHour
            remainingHours = if (isSleepTime) {
                0f
            } else if (nowDecimal >= wakeHour) {
                (24f - nowDecimal + bedtimeHour).coerceAtLeast(0f)
            } else {
                (bedtimeHour - nowDecimal).coerceAtLeast(0f)
            }
        }

        if (isSleepTime) {
            val amPmWake = if (wakeHour == 0) "12:00 AM" else if (wakeHour < 12) "$wakeHour:00 AM" else if (wakeHour == 12) "12:00 PM" else "${wakeHour - 12}:00 PM"
            return ActiveHoursResult(
                remainingHours = 0f,
                isSleepTime = true,
                displayText = "Sleep Time (Waking at $amPmWake)",
                shortDisplayText = "Sleep Schedule"
            )
        } else {
            val totalMinutes = (remainingHours * 60).toInt()
            val remH = totalMinutes / 60
            val remM = totalMinutes % 60
            val timeStr = if (remH > 0) "${remH}h ${remM}m" else "${remM}m"
            return ActiveHoursResult(
                remainingHours = remainingHours,
                isSleepTime = false,
                displayText = "$timeStr left before bedtime",
                shortDisplayText = "Active: %.1fh left".format(remainingHours)
            )
        }
    }
}
