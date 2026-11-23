package com.theadditya.hanky.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.util.ActiveHoursCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class InactivityReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_INACTIVITY_CHECK = "com.theadditya.hanky.ACTION_INACTIVITY_CHECK"
        const val ACTION_TEST_CHIME = "com.theadditya.hanky.ACTION_TEST_CHIME"
        const val NOTIFICATION_ID = 3001
        private var activeRingtone: Ringtone? = null

        fun stopActiveRingtone() {
            try {
                if (activeRingtone?.isPlaying == true) {
                    activeRingtone?.stop()
                }
                activeRingtone = null
            } catch (ignored: Exception) {}
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val isTest = intent.action == ACTION_TEST_CHIME

        if (!isTest) {
            // 1. Check if user is actively focusing right now
            val focusState = FocusForegroundService.serviceState.value
            if (focusState is FocusForegroundService.FocusState.Running && !focusState.isPaused) {
                // User is actively focusing! Do not alarm. Reschedule for 1 hour.
                InactivityReminderManager.scheduleInactivityAlarm(context)
                return
            }

            // 2. Check waking hours (do not ring alarm while the user is sleeping)
            CoroutineScope(Dispatchers.IO).launch {
                val prefs = HankyApplication.instance.preferencesManager
                val wakeHour = prefs.wakeHour.first()
                val bedtimeHour = prefs.bedtimeHour.first()

                val activeHours = ActiveHoursCalculator.calculate(wakeHour, bedtimeHour)

                if (activeHours.isSleepTime) {
                    // Currently in sleep schedule: reschedule check
                    InactivityReminderManager.scheduleInactivityAlarm(context)
                    return@launch
                }

                fireInactivityNotificationAndRingtone(context)
                InactivityReminderManager.scheduleInactivityAlarm(context)
            }
        } else {
            fireInactivityNotificationAndRingtone(context, isTest = true)
        }
    }

    private fun fireInactivityNotificationAndRingtone(context: Context, isTest: Boolean = false) {
        // 1. Resolve custom or system alarm ringtone
        val repo = HankyApplication.instance.repository
        val customUriStr = runCatching {
            kotlinx.coroutines.runBlocking { repo.preferences.customAlarmUri.first() }
        }.getOrNull()

        val defaultAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val alarmUri: Uri = if (!customUriStr.isNullOrBlank()) {
            try {
                Uri.parse(customUriStr)
            } catch (e: Exception) {
                defaultAlarmUri
            }
        } else {
            defaultAlarmUri
        }

        // 2. Play strong ringtone for 6 seconds
        try {
            activeRingtone?.stop()
            var ringtone = RingtoneManager.getRingtone(context, alarmUri)
            if (ringtone == null && alarmUri != defaultAlarmUri) {
                ringtone = RingtoneManager.getRingtone(context, defaultAlarmUri)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                ringtone?.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            }
            ringtone?.play()
            activeRingtone = ringtone

            // Auto-stop ringtone after 6 seconds
            CoroutineScope(Dispatchers.Default).launch {
                delay(6000)
                try {
                    if (activeRingtone?.isPlaying == true) {
                        activeRingtone?.stop()
                    }
                    activeRingtone = null
                } catch (ignored: Exception) {}
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 3. Vibrate strongly
        vibrateStrongly(context)

        // 4. Send high-priority notification with alarm attributes
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) "Test Inactivity Chime (Strong Ringtone)" else "Time to Focus! Inactive for 1 Hour"
        val message = if (isTest) {
            "Testing loud alarm ringtone & vibration. Inactivity alerts will fire like this every 60m of inactivity."
        } else {
            "You haven't made progress on your daily tasks in the last 60 minutes. Get back to work!"
        }

        val notification = NotificationCompat.Builder(context, HankyApplication.REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(alarmUri)
            .setVibrate(longArrayOf(0, 800, 400, 800, 400, 1200))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.notify(NOTIFICATION_ID, notification)
    }

    private fun vibrateStrongly(context: Context) {
        try {
            val pattern = longArrayOf(0, 800, 400, 800, 400, 1200)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val vibrator = vibratorManager?.defaultVibrator
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, -1)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
