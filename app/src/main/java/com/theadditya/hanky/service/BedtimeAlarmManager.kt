package com.theadditya.hanky.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import java.util.Calendar

object BedtimeAlarmManager {

    private const val ALARM_REQUEST_CODE = 3002
    private const val SHOW_INTENT_REQUEST_CODE = 3003

    /**
     * Schedules the exact morning alarm at the end of bedtime (user's wake-up time).
     * Uses setAlarmClock when exact alarms are permitted so Doze mode never throttles wake-up.
     */
    fun scheduleWakeAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = HankyApplication.instance.preferencesManager

        if (!prefs.cachedBedtimeAlarmEnabled) {
            cancelWakeAlarm(context)
            return
        }

        val wakeHour = prefs.cachedWakeHour
        val wakeMinute = prefs.cachedWakeMinute

        val targetCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, wakeHour)
            set(Calendar.MINUTE, wakeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // If the wake time has already passed today, schedule for tomorrow morning
        if (targetCal.timeInMillis <= System.currentTimeMillis()) {
            targetCal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val intent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_BEDTIME_WAKE_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            showAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = targetCal.timeInMillis

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else true

            if (canExact) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } catch (_: Exception) {}
        }
    }

    /**
     * Cancels any pending morning wake-up alarm.
     */
    fun cancelWakeAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_BEDTIME_WAKE_ALARM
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
     * Stops any currently sounding wake-up alarm.
     */
    fun stopActiveAlarm(context: Context) {
        BedtimeAlarmReceiver.stopActiveRingtone(context)
    }

    /**
     * Manually triggers a test of the morning wake-up alarm.
     */
    fun triggerTestAlarm(context: Context) {
        val intent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_TEST_WAKE_ALARM
        }
        context.sendBroadcast(intent)
    }
}
