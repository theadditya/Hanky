package com.theadditya.hanky.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object InactivityReminderManager {

    const val ONE_HOUR_MILLIS = 60 * 60 * 1000L // 1 hour
    private const val PREFS_NAME = "hanky_inactivity_prefs"
    private const val KEY_LAST_ACTIVE_TIME = "last_active_time"
    private const val ALARM_REQUEST_CODE = 3001

    /**
     * Schedule the next 1-hour inactivity check alarm.
     */
    fun scheduleInactivityAlarm(context: Context, delayMillis: Long = ONE_HOUR_MILLIS) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, InactivityReceiver::class.java).apply {
            action = InactivityReceiver.ACTION_INACTIVITY_CHECK
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = System.currentTimeMillis() + delayMillis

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
            // Fallback to standard set
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } catch (ignored: Exception) {}
        }
    }

    /**
     * Cancel any pending inactivity alarm (e.g. while actively focusing).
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
     * Record activity and restart the 1-hour inactivity countdown.
     */
    fun recordActivity(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis()).apply()
        scheduleInactivityAlarm(context, ONE_HOUR_MILLIS)
    }

    /**
     * Get the timestamp of the last recorded activity.
     */
    fun getLastActiveTime(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis())
    }

    /**
     * Test function: Immediately fire the strong chime and notification for user verification.
     */
    fun triggerTestChime(context: Context) {
        val intent = Intent(context, InactivityReceiver::class.java).apply {
            action = InactivityReceiver.ACTION_TEST_CHIME
        }
        context.sendBroadcast(intent)
    }
}
