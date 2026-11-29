package com.theadditya.hanky.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.R
import com.theadditya.hanky.ui.alarm.WakeAlarmActivity
import com.theadditya.hanky.util.ActiveHoursCalculator

class BedtimeAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_BEDTIME_WAKE_ALARM = "com.theadditya.hanky.ACTION_BEDTIME_WAKE_ALARM"
        const val ACTION_DISMISS_BEDTIME_ALARM = "com.theadditya.hanky.ACTION_DISMISS_BEDTIME_ALARM"
        const val ACTION_TEST_WAKE_ALARM = "com.theadditya.hanky.ACTION_TEST_WAKE_ALARM"
        const val ACTION_SNOOZE_WAKE_ALARM = "com.theadditya.hanky.ACTION_SNOOZE_WAKE_ALARM"
        const val ACTION_FIRE_SNOOZE_ALARM = "com.theadditya.hanky.ACTION_FIRE_SNOOZE_ALARM"
        const val ACTION_CANCEL_SNOOZE_ALARM = "com.theadditya.hanky.ACTION_CANCEL_SNOOZE_ALARM"
        const val ACTION_SILENCE_WAKE_ALARM = "com.theadditya.hanky.ACTION_SILENCE_WAKE_ALARM"
        const val NOTIFICATION_ID = 3002

        fun stopActiveRingtone(context: Context) {
            WakeAlarmService.stop(context)
            BedtimeAlarmManager.cancelSnoozeAlarm(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DISMISS_BEDTIME_ALARM -> {
                stopActiveRingtone(context)
            }
            ACTION_SNOOZE_WAKE_ALARM -> {
                WakeAlarmService.snooze(context)
            }
            ACTION_SILENCE_WAKE_ALARM -> {
                WakeAlarmService.silence(context)
            }
            ACTION_CANCEL_SNOOZE_ALARM -> {
                BedtimeAlarmManager.cancelSnoozeAlarm(context)
            }
            ACTION_FIRE_SNOOZE_ALARM -> {
                val snoozeCount = intent.getIntExtra(WakeAlarmService.EXTRA_SNOOZE_COUNT, 1)
                val isTest = intent.getBooleanExtra(WakeAlarmService.EXTRA_IS_TEST, false)
                BedtimeAlarmManager.cancelSnoozeAlarm(context)
                val prefs = HankyApplication.instance.preferencesManager
                if (isTest || (prefs.cachedBedtimeAlarmEnabled && prefs.cachedIsLoggedIn)) {
                    launchWakeAlarm(context, isTest = isTest, snoozeCount = snoozeCount)
                }
            }
            ACTION_BEDTIME_WAKE_ALARM -> {
                val prefs = HankyApplication.instance.preferencesManager
                // 1. Clear any past skipped date & reschedule next valid morning alarm
                prefs.setSkippedWakeDate(null)
                BedtimeAlarmManager.cancelSnoozeAlarm(context)
                BedtimeAlarmManager.scheduleWakeAlarm(context)

                // 2. Resume daytime reminders since bedtime has ended
                InactivityReminderManager.scheduleInactivityAlarm(context)
                DailyPlanningReminderManager.scheduleNextPlanningReminder(context)

                // 3. Ring full-screen morning alarm via WakeAlarmService
                if (prefs.cachedBedtimeAlarmEnabled && prefs.cachedIsLoggedIn) {
                    launchWakeAlarm(context, isTest = false, snoozeCount = 0)
                }
            }
            ACTION_TEST_WAKE_ALARM -> {
                launchWakeAlarm(context, isTest = true, snoozeCount = 0)
            }
        }
    }

    private fun launchWakeAlarm(context: Context, isTest: Boolean, snoozeCount: Int) {
        try {
            WakeAlarmService.start(context, isTest = isTest, snoozeCount = snoozeCount)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback for OEM ROMs that restrict background foreground-service start
            fireFallbackAlarm(context, isTest, snoozeCount)
        }
    }

    private fun fireFallbackAlarm(context: Context, isTest: Boolean, snoozeCount: Int) {
        val prefs = HankyApplication.instance.preferencesManager
        val customUriStr = prefs.getCustomAlarmUriNow()
        val ringDurationMs = prefs.cachedAlarmRingDurationMinutes * 60_000L
        val vibrate = prefs.cachedAlarmVibrationEnabled

        AlarmSoundController.playTimed(
            context = context,
            kind = AlarmSoundController.ToneKind.ALARM,
            mode = if (isTest) AlarmSoundController.PlaybackMode.TESTING_ALARM else AlarmSoundController.PlaybackMode.ACTIVE_ALARM,
            customUriStr = customUriStr,
            durationMs = ringDurationMs.coerceAtMost(30_000L),
            vibrationPattern = if (vibrate) longArrayOf(0, 800, 400, 800, 400, 1200) else null,
            repeatVibration = vibrate,
            gradualVolumeDurationMs = if (prefs.cachedAlarmGradualVolume) 20_000L else 0L
        )

        val wakeFormatted = ActiveHoursCalculator.formatTime(prefs.cachedWakeHour, prefs.cachedWakeMinute)
        val copy = NotificationCopyRegistry.getWakeUpCopy(prefs.getCurrentNotificationPersona(), wakeFormatted)
        val customLabel = prefs.cachedAlarmLabel.trim()
        val title = when {
            isTest -> "Test · ${customLabel.ifBlank { copy.title }}"
            customLabel.isNotBlank() -> customLabel
            else -> copy.title
        }
        if (!isTest && snoozeCount == 0) {
            NotificationDispatcher.saveNotificationToDb(
                category = NotificationCategory.WAKE_UP,
                title = title,
                body = copy.body
            )
        }

        val fullScreenIntent = Intent(context, WakeAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
            action = ACTION_DISMISS_BEDTIME_ALARM
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID + 10,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, HankyApplication.BEDTIME_ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(title)
            .setContentText(copy.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)

        if (AlarmScheduleCalculator.canSnooze(snoozeCount, prefs.cachedAlarmMaxSnoozes)) {
            val snoozeIntent = Intent(context, BedtimeAlarmReceiver::class.java).apply {
                action = ACTION_SNOOZE_WAKE_ALARM
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                NOTIFICATION_ID + 11,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_stat_hanky,
                "Snooze ${prefs.cachedAlarmSnoozeMinutes}m",
                snoozePendingIntent
            )
        }
        builder.addAction(R.drawable.ic_stat_hanky, "Stop Alarm", dismissPendingIntent)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, builder.build())

        runCatching { context.startActivity(fullScreenIntent) }
    }
}
