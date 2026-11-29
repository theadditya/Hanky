package com.theadditya.hanky.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.R
import com.theadditya.hanky.util.ActiveHoursCalculator
import java.util.Calendar

object BedtimeAlarmManager {

    private const val ALARM_REQUEST_CODE = 3002
    private const val SHOW_INTENT_REQUEST_CODE = 3003
    private const val SNOOZE_ALARM_REQUEST_CODE = 3004
    const val SNOOZE_NOTIFICATION_ID = 3005

    /**
     * Schedules the next morning wake-up alarm matching the user's configured wake time,
     * active weekday mask, and optional skipped date using setAlarmClock when permitted.
     */
    fun scheduleWakeAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = HankyApplication.instance.preferencesManager

        if (!prefs.cachedBedtimeAlarmEnabled) {
            cancelWakeAlarm(context)
            return
        }

        val now = System.currentTimeMillis()
        // Clear stale skipped date once that calendar day has passed
        val skippedDate = prefs.cachedSkippedWakeDate
        if (!skippedDate.isNullOrBlank()) {
            val todayKey = AlarmScheduleCalculator.formatDateKey(Calendar.getInstance())
            if (skippedDate < todayKey) {
                prefs.setSkippedWakeDate(null)
            }
        }

        val triggerAtMillis = AlarmScheduleCalculator.nextWakeTriggerMillis(
            nowMillis = now,
            wakeHour = prefs.cachedWakeHour,
            wakeMinute = prefs.cachedWakeMinute,
            activeDaysMask = prefs.cachedAlarmActiveDaysMask,
            skippedDateStr = prefs.cachedSkippedWakeDate
        )

        if (triggerAtMillis == null) {
            cancelWakeAlarm(context)
            return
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

        scheduleAlarmClockExact(context, alarmManager, triggerAtMillis, pendingIntent)
    }

    /**
     * Returns the epoch millis of the next scheduled morning alarm, or null if disabled/no days active.
     */
    fun getNextScheduledWakeMillis(includeSkipped: Boolean = true): Long? {
        val prefs = HankyApplication.instance.preferencesManager
        if (!prefs.cachedBedtimeAlarmEnabled) return null
        return AlarmScheduleCalculator.nextWakeTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            wakeHour = prefs.cachedWakeHour,
            wakeMinute = prefs.cachedWakeMinute,
            activeDaysMask = prefs.cachedAlarmActiveDaysMask,
            skippedDateStr = if (includeSkipped) prefs.cachedSkippedWakeDate else null
        )
    }

    /**
     * Skips the next upcoming wake alarm occurrence once without disabling the schedule.
     */
    fun skipNextAlarm(context: Context) {
        val prefs = HankyApplication.instance.preferencesManager
        val nextUnfiltered = AlarmScheduleCalculator.nextWakeTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            wakeHour = prefs.cachedWakeHour,
            wakeMinute = prefs.cachedWakeMinute,
            activeDaysMask = prefs.cachedAlarmActiveDaysMask,
            skippedDateStr = null
        ) ?: return

        val cal = Calendar.getInstance().apply { timeInMillis = nextUnfiltered }
        prefs.setSkippedWakeDate(AlarmScheduleCalculator.formatDateKey(cal))
        scheduleWakeAlarm(context)
    }

    fun clearSkippedAlarm(context: Context) {
        HankyApplication.instance.preferencesManager.setSkippedWakeDate(null)
        scheduleWakeAlarm(context)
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
            pendingIntent.cancel()
        }
    }

    /**
     * Schedules a one-off snooze alarm independently of the daily recurring schedule,
     * and displays a silent ongoing notification with a Cancel Snooze action.
     */
    fun scheduleSnoozeAlarm(
        context: Context,
        snoozeMinutes: Int,
        nextSnoozeCount: Int,
        isTest: Boolean = false
    ): Long? {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val prefs = HankyApplication.instance.preferencesManager
        val triggerAtMillis = AlarmScheduleCalculator.nextSnoozeTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            snoozeMinutes = snoozeMinutes
        )

        if (!isTest) {
            prefs.setSnoozeState(triggerAtMillis, nextSnoozeCount)
        }

        val intent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_FIRE_SNOOZE_ALARM
            putExtra(WakeAlarmService.EXTRA_SNOOZE_COUNT, nextSnoozeCount)
            putExtra(WakeAlarmService.EXTRA_IS_TEST, isTest)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            SNOOZE_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleAlarmClockExact(context, alarmManager, triggerAtMillis, pendingIntent)
        postSnoozeCountdownNotification(context, triggerAtMillis, nextSnoozeCount, isTest)
        return triggerAtMillis
    }

    fun cancelSnoozeAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val intent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_FIRE_SNOOZE_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            SNOOZE_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        HankyApplication.instance.preferencesManager.clearSnoozeState()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(SNOOZE_NOTIFICATION_ID)
    }

    fun restorePendingSnoozeIfNeeded(context: Context) {
        val prefs = HankyApplication.instance.preferencesManager
        val triggerAtMillis = prefs.cachedSnoozeTriggerAtMillis
        val snoozeCount = prefs.cachedSnoozeCount
        if (triggerAtMillis <= 0L) return

        val remainingMs = triggerAtMillis - System.currentTimeMillis()
        if (remainingMs <= 2_000L) {
            cancelSnoozeAlarm(context)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_FIRE_SNOOZE_ALARM
            putExtra(WakeAlarmService.EXTRA_SNOOZE_COUNT, snoozeCount)
            putExtra(WakeAlarmService.EXTRA_IS_TEST, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            SNOOZE_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmClockExact(context, alarmManager, triggerAtMillis, pendingIntent)
        postSnoozeCountdownNotification(context, triggerAtMillis, snoozeCount, isTest = false)
    }

    private fun postSnoozeCountdownNotification(
        context: Context,
        triggerAtMillis: Long,
        snoozeCount: Int,
        isTest: Boolean
    ) {
        val cal = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }
        val formattedTime = ActiveHoursCalculator.formatTime(
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            SNOOZE_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_CANCEL_SNOOZE_ALARM
        }
        val cancelPendingIntent = PendingIntent.getBroadcast(
            context,
            SNOOZE_NOTIFICATION_ID + 1,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titlePrefix = if (isTest) "Test · " else ""
        val notification = NotificationCompat.Builder(context, HankyApplication.SNOOZE_STATUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle("${titlePrefix}Morning Alarm Snoozed")
            .setContentText("Rings again at $formattedTime (Snooze #$snoozeCount)")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .addAction(R.drawable.ic_stat_hanky, "Cancel Snooze", cancelPendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(SNOOZE_NOTIFICATION_ID, notification)
    }

    private fun scheduleAlarmClockExact(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val showAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            showAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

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
     * Stops any currently sounding wake-up alarm and clears pending snoozes.
     */
    fun stopActiveAlarm(context: Context) {
        BedtimeAlarmReceiver.stopActiveRingtone(context)
    }

    /**
     * Manually triggers a full-screen preview of the morning wake-up alarm.
     */
    fun triggerTestAlarm(context: Context) {
        val intent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_TEST_WAKE_ALARM
        }
        context.sendBroadcast(intent)
    }
}
