package com.theadditya.hanky.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.R
import com.theadditya.hanky.util.ActiveHoursCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class BedtimeAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_BEDTIME_WAKE_ALARM = "com.theadditya.hanky.ACTION_BEDTIME_WAKE_ALARM"
        const val ACTION_DISMISS_BEDTIME_ALARM = "com.theadditya.hanky.ACTION_DISMISS_BEDTIME_ALARM"
        const val ACTION_TEST_WAKE_ALARM = "com.theadditya.hanky.ACTION_TEST_WAKE_ALARM"
        const val NOTIFICATION_ID = 3002

        fun stopActiveRingtone(context: Context) {
            WakeAlarmService.stop(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DISMISS_BEDTIME_ALARM -> {
                WakeAlarmService.stop(context)
            }
            ACTION_BEDTIME_WAKE_ALARM -> {
                // 1. Reschedule tomorrow's wake alarm
                BedtimeAlarmManager.scheduleWakeAlarm(context)

                // 2. Resume daytime reminders since bedtime has ended
                InactivityReminderManager.scheduleInactivityAlarm(context)
                DailyPlanningReminderManager.scheduleNextPlanningReminder(context)

                // 3. Sound the morning alarm & post notification via WakeAlarmService
                val prefs = HankyApplication.instance.preferencesManager
                if (prefs.cachedBedtimeAlarmEnabled && prefs.cachedIsLoggedIn) {
                    launchWakeAlarm(context, isTest = false)
                }
            }
            ACTION_TEST_WAKE_ALARM -> {
                launchWakeAlarm(context, isTest = true)
            }
        }
    }

    private fun launchWakeAlarm(context: Context, isTest: Boolean) {
        try {
            WakeAlarmService.start(context, isTest = isTest)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback for OEM ROMs that restrict background foreground-service start
            fireFallbackAlarm(context, isTest)
        }
    }

    private fun fireFallbackAlarm(context: Context, isTest: Boolean) {
        val prefs = HankyApplication.instance.preferencesManager
        val customUriStr = prefs.getCustomAlarmUriNow()

        AlarmSoundController.playTimed(
            context = context,
            kind = AlarmSoundController.ToneKind.ALARM,
            mode = if (isTest) AlarmSoundController.PlaybackMode.TESTING_ALARM else AlarmSoundController.PlaybackMode.ACTIVE_ALARM,
            customUriStr = customUriStr,
            durationMs = 15_000L,
            vibrationPattern = longArrayOf(0, 1000, 500, 1000, 500, 1500)
        )

        val wakeFormatted = ActiveHoursCalculator.formatTime(prefs.cachedWakeHour, prefs.cachedWakeMinute)
        val copy = NotificationCopyRegistry.getWakeUpCopy(prefs.getCurrentNotificationPersona(), wakeFormatted)
        if (!isTest) {
            NotificationDispatcher.saveNotificationToDb(
                category = NotificationCategory.WAKE_UP,
                title = copy.title,
                body = copy.body
            )
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_DISMISS_ALARMS, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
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

        val notification = NotificationCompat.Builder(context, HankyApplication.BEDTIME_ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(if (isTest) "Test · ${copy.title}" else copy.title)
            .setContentText(copy.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_stat_hanky, "I'm Up", contentPendingIntent)
            .addAction(R.drawable.ic_stat_hanky, "Stop Alarm", dismissPendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, notification)
    }
}
