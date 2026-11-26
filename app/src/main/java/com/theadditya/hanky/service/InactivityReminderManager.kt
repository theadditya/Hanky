package com.theadditya.hanky.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.util.ActiveHoursCalculator
import java.util.Calendar

object InactivityReminderManager {

    const val ONE_HOUR_MILLIS = 60 * 60 * 1000L // Default 1 hour
    private const val PREFS_NAME = "hanky_inactivity_prefs"
    private const val KEY_LAST_ACTIVE_TIME = "last_active_time"
    private const val ALARM_REQUEST_CODE = 3001

    private fun configuredDelayMillis(): Long {
        val mins = HankyApplication.instance.preferencesManager.getInactivityIntervalMinutesNow()
        return mins.coerceIn(15, 240) * 60_000L
    }

    /**
     * Only schedules an inactivity alarm if none is currently pending,
     * so opening the app does not reset an active countdown.
     */
    fun ensureInactivityAlarmScheduled(context: Context) {
        val prefs = HankyApplication.instance.preferencesManager
        if (!prefs.isInactivityReminderEnabledNow() || !prefs.cachedIsLoggedIn) {
            cancelInactivityAlarm(context)
            return
        }

        val focusState = FocusForegroundService.serviceState.value
        if (focusState is FocusForegroundService.FocusState.Running && !focusState.isPaused) {
            return
        }

        val intent = Intent(context, InactivityReceiver::class.java).apply {
            action = InactivityReceiver.ACTION_INACTIVITY_CHECK
        }
        val existing = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing == null) {
            scheduleInactivityAlarm(context)
        }
    }

    /**
     * Schedule the next inactivity check alarm.
     * Automatically skips during bedtime and waits until wake-up + interval.
     */
    fun scheduleInactivityAlarm(context: Context, delayMillis: Long = configuredDelayMillis()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = HankyApplication.instance.preferencesManager

        if (!prefs.isInactivityReminderEnabledNow() || !prefs.cachedIsLoggedIn) {
            cancelInactivityAlarm(context)
            return
        }

        val cal = Calendar.getInstance()
        val isSleeping = ActiveHoursCalculator.isWithinBedtime(
            nowHour = cal.get(Calendar.HOUR_OF_DAY),
            nowMinute = cal.get(Calendar.MINUTE),
            bedHour = prefs.cachedBedtimeHour,
            bedMinute = prefs.cachedBedtimeMinute,
            wakeHour = prefs.cachedWakeHour,
            wakeMinute = prefs.cachedWakeMinute
        )

        val actualDelay: Long = if (isSleeping) {
            val wakeCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, prefs.cachedWakeHour)
                set(Calendar.MINUTE, prefs.cachedWakeMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (wakeCal.timeInMillis <= System.currentTimeMillis()) {
                wakeCal.add(Calendar.DAY_OF_YEAR, 1)
            }
            // First daytime inactivity check fires one interval after wake-up time
            (wakeCal.timeInMillis - System.currentTimeMillis() + delayMillis).coerceAtLeast(delayMillis)
        } else {
            delayMillis
        }

        val intent = Intent(context, InactivityReceiver::class.java).apply {
            action = InactivityReceiver.ACTION_INACTIVITY_CHECK
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = System.currentTimeMillis() + actualDelay

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                    } else {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } catch (_: Exception) {}
        }
    }

    fun snoozeInactivityAlarm(context: Context, minutes: Int = 15) {
        scheduleInactivityAlarm(context, minutes.coerceAtLeast(1) * 60_000L)
    }

    /**
     * Cancel any pending inactivity alarm (e.g. while actively focusing or logged out).
     */
    fun cancelInactivityAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, InactivityReceiver::class.java).apply {
            action = InactivityReceiver.ACTION_INACTIVITY_CHECK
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

    /**
     * Record activity and restart the inactivity countdown.
     */
    fun recordActivity(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis()).apply()
        scheduleInactivityAlarm(context, configuredDelayMillis())
    }

    /**
     * Get the timestamp of the last recorded activity.
     */
    fun getLastActiveTime(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis())
    }

    /**
     * Test function: Immediately fire the strong chime and interactive notification for verification.
     */
    fun triggerTestChime(context: Context) {
        val intent = Intent(context, InactivityReceiver::class.java).apply {
            action = InactivityReceiver.ACTION_TEST_CHIME
        }
        context.sendBroadcast(intent)
    }
}
