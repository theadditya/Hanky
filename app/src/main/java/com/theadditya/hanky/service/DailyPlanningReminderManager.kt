package com.theadditya.hanky.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.util.ActiveHoursCalculator
import java.time.LocalDate
import java.util.Calendar

/**
 * Schedules up to 2 gentle planning reminders per day (morning + late afternoon/evening)
 * when the user has 0 tasks logged for today. Never fires hourly alarms.
 */
object DailyPlanningReminderManager {

    private const val PREFS_NAME = "hanky_planning_prefs"
    private const val KEY_SENT_DATE = "planning_sent_date"
    private const val KEY_SENT_COUNT = "planning_sent_count"
    private const val KEY_SENT_MASK = "planning_sent_mask"
    private const val ALARM_REQUEST_CODE = 3010
    const val MAX_DAILY_PLANNING_REMINDERS = 2

    data class PlanningSlot(
        val triggerAtMillis: Long,
        val slotIndex: Int // 0 = morning, 1 = evening
    )

    /**
     * Pure calculation of today's morning & evening planning reminder offsets (minutes from midnight)
     * kept strictly within the user's waking hours.
     */
    internal fun computeSlotMinutes(
        wakeHour: Int,
        wakeMinute: Int,
        bedHour: Int,
        bedMinute: Int
    ): Pair<Int, Int> {
        val sleepMin = ActiveHoursCalculator.calculateSleepDurationMinutes(bedHour, bedMinute, wakeHour, wakeMinute)
        val wakingMin = (1440 - sleepMin).coerceAtLeast(120)
        val wakeTotal = wakeHour * 60 + wakeMinute

        val morningOffset = minOf(120, wakingMin / 4)
        val eveningOffset = maxOf(wakingMin - 240, (wakingMin * 2) / 3)

        val morningMinOfDay = (wakeTotal + morningOffset) % 1440
        val eveningMinOfDay = (wakeTotal + eveningOffset) % 1440
        return morningMinOfDay to eveningMinOfDay
    }

    internal fun selectNextSlot(
        nowMillis: Long,
        wakeHour: Int,
        wakeMinute: Int,
        bedHour: Int,
        bedMinute: Int,
        sentTodayCount: Int,
        sentMask: Int
    ): PlanningSlot {
        val (morningMin, eveningMin) = computeSlotMinutes(wakeHour, wakeMinute, bedHour, bedMinute)

        fun millisForMinuteOffset(dayOffset: Int, minOfDay: Int): Long {
            return Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, minOfDay / 60)
                set(Calendar.MINUTE, minOfDay % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val todayMorning = millisForMinuteOffset(0, morningMin)
        val todayEvening = millisForMinuteOffset(0, eveningMin)
        val tomorrowMorning = millisForMinuteOffset(1, morningMin)

        if (sentTodayCount >= MAX_DAILY_PLANNING_REMINDERS) {
            return PlanningSlot(tomorrowMorning, 0)
        }

        val candidates = listOf(
            PlanningSlot(todayMorning, 0),
            PlanningSlot(todayEvening, 1)
        )
            .filter { (sentMask and (1 shl it.slotIndex)) == 0 }
            .filter { it.triggerAtMillis > nowMillis + 60_000L }
            .sortedBy { it.triggerAtMillis }

        return candidates.firstOrNull() ?: PlanningSlot(tomorrowMorning, 0)
    }

    fun canSendAnotherToday(context: Context, slotIndex: Int): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString(KEY_SENT_DATE, null)
        if (savedDate != today) return true
        val count = prefs.getInt(KEY_SENT_COUNT, 0)
        val mask = prefs.getInt(KEY_SENT_MASK, 0)
        return count < MAX_DAILY_PLANNING_REMINDERS && (mask and (1 shl slotIndex)) == 0
    }

    fun recordPlanningReminderSent(context: Context, slotIndex: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString(KEY_SENT_DATE, null)
        val prevCount = if (savedDate == today) prefs.getInt(KEY_SENT_COUNT, 0) else 0
        val prevMask = if (savedDate == today) prefs.getInt(KEY_SENT_MASK, 0) else 0

        prefs.edit()
            .putString(KEY_SENT_DATE, today)
            .putInt(KEY_SENT_COUNT, (prevCount + 1).coerceAtMost(MAX_DAILY_PLANNING_REMINDERS))
            .putInt(KEY_SENT_MASK, prevMask or (1 shl slotIndex))
            .apply()
    }

    fun scheduleNextPlanningReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val appPrefs = HankyApplication.instance.preferencesManager

        if (!appPrefs.cachedIsLoggedIn || !appPrefs.isInactivityReminderEnabledNow()) {
            cancelPlanningReminders(context)
            return
        }

        val statePrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val savedDate = statePrefs.getString(KEY_SENT_DATE, null)
        val sentCount = if (savedDate == today) statePrefs.getInt(KEY_SENT_COUNT, 0) else 0
        val sentMask = if (savedDate == today) statePrefs.getInt(KEY_SENT_MASK, 0) else 0

        val nextSlot = selectNextSlot(
            nowMillis = System.currentTimeMillis(),
            wakeHour = appPrefs.cachedWakeHour,
            wakeMinute = appPrefs.cachedWakeMinute,
            bedHour = appPrefs.cachedBedtimeHour,
            bedMinute = appPrefs.cachedBedtimeMinute,
            sentTodayCount = sentCount,
            sentMask = sentMask
        )

        val intent = Intent(context, DailyPlanningReceiver::class.java).apply {
            action = DailyPlanningReceiver.ACTION_PLANNING_CHECK
            putExtra(DailyPlanningReceiver.EXTRA_SLOT_INDEX, nextSlot.slotIndex)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSlot.triggerAtMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, nextSlot.triggerAtMillis, pendingIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelPlanningReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyPlanningReceiver::class.java).apply {
            action = DailyPlanningReceiver.ACTION_PLANNING_CHECK
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }
}
