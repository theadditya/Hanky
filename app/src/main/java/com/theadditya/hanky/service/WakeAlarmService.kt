package com.theadditya.hanky.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.R
import com.theadditya.hanky.util.ActiveHoursCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Short-lived foreground service that keeps the 60-second morning wake-up alarm alive
 * without being killed after BroadcastReceiver's ~10s execution budget.
 */
class WakeAlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        const val ACTION_START_WAKE_ALARM = "com.theadditya.hanky.ACTION_START_WAKE_ALARM"
        const val ACTION_TEST_WAKE_ALARM = "com.theadditya.hanky.ACTION_TEST_WAKE_ALARM"
        const val ACTION_STOP_WAKE_ALARM = "com.theadditya.hanky.ACTION_STOP_WAKE_ALARM"
        private const val ALARM_DURATION_MS = 60_000L

        fun start(context: Context, isTest: Boolean) {
            val intent = Intent(context, WakeAlarmService::class.java).apply {
                action = if (isTest) ACTION_TEST_WAKE_ALARM else ACTION_START_WAKE_ALARM
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            AlarmSoundController.stop(context)
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(BedtimeAlarmReceiver.NOTIFICATION_ID)
            }
            runCatching {
                context.stopService(Intent(context, WakeAlarmService::class.java))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_WAKE_ALARM -> {
                AlarmSoundController.stop(this)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_WAKE_ALARM, ACTION_TEST_WAKE_ALARM -> {
                val isTest = intent.action == ACTION_TEST_WAKE_ALARM
                startForeground(
                    BedtimeAlarmReceiver.NOTIFICATION_ID,
                    buildWakeNotification(isTest = isTest)
                )
                serviceScope.launch {
                    val prefs = HankyApplication.instance.preferencesManager
                    val customUriStr = prefs.getCustomAlarmUriNow()
                    AlarmSoundController.playTimed(
                        context = this@WakeAlarmService,
                        kind = AlarmSoundController.ToneKind.ALARM,
                        mode = if (isTest) AlarmSoundController.PlaybackMode.TESTING_ALARM else AlarmSoundController.PlaybackMode.ACTIVE_ALARM,
                        customUriStr = customUriStr,
                        durationMs = ALARM_DURATION_MS,
                        vibrationPattern = longArrayOf(0, 1000, 500, 1000, 500, 1500),
                        onTimeout = {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                    )
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun buildWakeNotification(isTest: Boolean): Notification {
        val prefs = HankyApplication.instance.preferencesManager
        val wakeFormatted = ActiveHoursCalculator.formatTime(prefs.cachedWakeHour, prefs.cachedWakeMinute)
        val persona = prefs.getCurrentNotificationPersona()
        val copy = NotificationCopyRegistry.getWakeUpCopy(persona, wakeFormatted)

        val title = if (isTest) "Test · ${copy.title}" else copy.title
        val message = if (isTest) {
            "Previewing your morning wake-up alarm. Tap Stop Alarm to end."
        } else {
            NotificationDispatcher.saveNotificationToDb(
                category = NotificationCategory.WAKE_UP,
                title = title,
                body = copy.body
            )
            copy.body
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_DISMISS_ALARMS, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            BedtimeAlarmReceiver.NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, BedtimeAlarmReceiver::class.java).apply {
            action = BedtimeAlarmReceiver.ACTION_DISMISS_BEDTIME_ALARM
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            this,
            BedtimeAlarmReceiver.NOTIFICATION_ID + 10,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, HankyApplication.BEDTIME_ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_stat_hanky, "I'm Up", contentPendingIntent)
            .addAction(R.drawable.ic_stat_hanky, "Stop Alarm", dismissPendingIntent)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        AlarmSoundController.stop(this)
        serviceScope.cancel()
    }
}
