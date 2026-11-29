package com.theadditya.hanky.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.R
import com.theadditya.hanky.ui.alarm.WakeAlarmActivity
import com.theadditya.hanky.util.ActiveHoursCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Foreground service driving the Morning Wake-Up Alarm lifecycle:
 * WakeLock acquisition, full-screen lockscreen Intent launch, gradual audio + looping vibration,
 * snooze scheduling, timeout auto-snooze, and clean dismissal.
 */
class WakeAlarmService : Service() {

    enum class DismissChallenge(val label: String) {
        SLIDE("Slide"),
        HOLD("Hold 2s"),
        MATH("Math");

        companion object {
            fun fromId(id: String?): DismissChallenge {
                return entries.firstOrNull { it.name.equals(id, ignoreCase = true) } ?: SLIDE
            }
        }
    }

    sealed class WakeAlarmState {
        data object Idle : WakeAlarmState()
        data class Ringing(
            val startedAtMillis: Long,
            val isTest: Boolean,
            val snoozeCount: Int,
            val maxSnoozes: Int,
            val snoozeMinutes: Int,
            val label: String,
            val title: String,
            val body: String,
            val dismissChallenge: DismissChallenge,
            val isSilenced: Boolean = false
        ) : WakeAlarmState()
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: PowerManager.WakeLock? = null

    companion object {
        const val ACTION_START_WAKE_ALARM = "com.theadditya.hanky.ACTION_START_WAKE_ALARM"
        const val ACTION_FIRE_SNOOZE_ALARM = "com.theadditya.hanky.ACTION_FIRE_SNOOZE_ALARM"
        const val ACTION_TEST_WAKE_ALARM = "com.theadditya.hanky.ACTION_TEST_WAKE_ALARM"
        const val ACTION_SNOOZE_WAKE_ALARM = "com.theadditya.hanky.ACTION_SNOOZE_WAKE_ALARM"
        const val ACTION_SILENCE_WAKE_ALARM = "com.theadditya.hanky.ACTION_SILENCE_WAKE_ALARM"
        const val ACTION_STOP_WAKE_ALARM = "com.theadditya.hanky.ACTION_STOP_WAKE_ALARM"

        const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"
        const val EXTRA_IS_TEST = "extra_is_test"
        private const val MISSED_ALARM_NOTIFICATION_ID = 3006

        private val _alarmState = MutableStateFlow<WakeAlarmState>(WakeAlarmState.Idle)
        val alarmState: StateFlow<WakeAlarmState> = _alarmState.asStateFlow()

        fun start(context: Context, isTest: Boolean, snoozeCount: Int = 0) {
            val intent = Intent(context, WakeAlarmService::class.java).apply {
                action = when {
                    isTest -> ACTION_TEST_WAKE_ALARM
                    snoozeCount > 0 -> ACTION_FIRE_SNOOZE_ALARM
                    else -> ACTION_START_WAKE_ALARM
                }
                putExtra(EXTRA_IS_TEST, isTest)
                putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun snooze(context: Context) {
            val current = _alarmState.value
            if (current is WakeAlarmState.Ringing) {
                val intent = Intent(context, WakeAlarmService::class.java).apply {
                    action = ACTION_SNOOZE_WAKE_ALARM
                }
                runCatching { context.startService(intent) }.onFailure {
                    performFallbackSnooze(context, current)
                }
            } else {
                val prefs = HankyApplication.instance.preferencesManager
                val count = prefs.cachedSnoozeCount
                if (AlarmScheduleCalculator.canSnooze(count, prefs.cachedAlarmMaxSnoozes)) {
                    BedtimeAlarmManager.scheduleSnoozeAlarm(
                        context = context,
                        snoozeMinutes = prefs.cachedAlarmSnoozeMinutes,
                        nextSnoozeCount = count + 1,
                        isTest = false
                    )
                }
                stop(context)
            }
        }

        fun silence(context: Context) {
            val current = _alarmState.value
            if (current !is WakeAlarmState.Ringing) return
            val intent = Intent(context, WakeAlarmService::class.java).apply {
                action = ACTION_SILENCE_WAKE_ALARM
            }
            runCatching { context.startService(intent) }.onFailure {
                AlarmSoundController.silenceCurrentPlayback(context)
                _alarmState.value = current.copy(isSilenced = true)
            }
        }

        fun silenceForCall(context: Context) {
            if (_alarmState.value is WakeAlarmState.Ringing) {
                silence(context)
            }
        }

        fun stop(context: Context) {
            _alarmState.value = WakeAlarmState.Idle
            AlarmSoundController.stop(context)
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(BedtimeAlarmReceiver.NOTIFICATION_ID)
            }
            runCatching {
                context.stopService(Intent(context, WakeAlarmService::class.java))
            }
        }

        private fun performFallbackSnooze(context: Context, ringing: WakeAlarmState.Ringing) {
            if (AlarmScheduleCalculator.canSnooze(ringing.snoozeCount, ringing.maxSnoozes)) {
                BedtimeAlarmManager.scheduleSnoozeAlarm(
                    context = context,
                    snoozeMinutes = ringing.snoozeMinutes,
                    nextSnoozeCount = ringing.snoozeCount + 1,
                    isTest = ringing.isTest
                )
            }
            stop(context)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_WAKE_ALARM -> {
                _alarmState.value = WakeAlarmState.Idle
                AlarmSoundController.stop(this)
                BedtimeAlarmManager.cancelSnoozeAlarm(this)
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE_WAKE_ALARM -> {
                val ringing = _alarmState.value as? WakeAlarmState.Ringing
                if (ringing != null && AlarmScheduleCalculator.canSnooze(ringing.snoozeCount, ringing.maxSnoozes)) {
                    BedtimeAlarmManager.scheduleSnoozeAlarm(
                        context = this,
                        snoozeMinutes = ringing.snoozeMinutes,
                        nextSnoozeCount = ringing.snoozeCount + 1,
                        isTest = ringing.isTest
                    )
                }
                _alarmState.value = WakeAlarmState.Idle
                AlarmSoundController.stop(this)
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SILENCE_WAKE_ALARM -> {
                val ringing = _alarmState.value as? WakeAlarmState.Ringing
                if (ringing != null && !ringing.isSilenced) {
                    AlarmSoundController.silenceCurrentPlayback(this)
                    val updated = ringing.copy(isSilenced = true)
                    _alarmState.value = updated
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.notify(BedtimeAlarmReceiver.NOTIFICATION_ID, buildWakeNotification(updated))
                }
                return START_NOT_STICKY
            }
            ACTION_START_WAKE_ALARM, ACTION_FIRE_SNOOZE_ALARM, ACTION_TEST_WAKE_ALARM -> {
                val isTest = intent.action == ACTION_TEST_WAKE_ALARM ||
                    intent.getBooleanExtra(EXTRA_IS_TEST, false)
                val snoozeCount = intent.getIntExtra(EXTRA_SNOOZE_COUNT, 0)
                startRinging(isTest = isTest, snoozeCount = snoozeCount)
            }
        }
        return START_NOT_STICKY
    }

    private fun startRinging(isTest: Boolean, snoozeCount: Int) {
        val prefs = HankyApplication.instance.preferencesManager
        val wakeFormatted = ActiveHoursCalculator.formatTime(prefs.cachedWakeHour, prefs.cachedWakeMinute)
        val persona = prefs.getCurrentNotificationPersona()
        val copy = NotificationCopyRegistry.getWakeUpCopy(persona, wakeFormatted)

        val customLabel = prefs.cachedAlarmLabel.trim()
        val baseTitle = customLabel.ifBlank { copy.title }
        val title = when {
            isTest -> "Test · $baseTitle"
            snoozeCount > 0 -> "Snooze #$snoozeCount · $baseTitle"
            else -> baseTitle
        }
        val body = if (isTest) {
            "Previewing your full-screen morning alarm. Slide to stop or test snooze."
        } else {
            if (snoozeCount == 0) {
                NotificationDispatcher.saveNotificationToDb(
                    category = NotificationCategory.WAKE_UP,
                    title = title,
                    body = copy.body
                )
            }
            copy.body
        }

        val ringDurationMs = prefs.cachedAlarmRingDurationMinutes.coerceIn(1, 15) * 60_000L
        val ringingState = WakeAlarmState.Ringing(
            startedAtMillis = System.currentTimeMillis(),
            isTest = isTest,
            snoozeCount = snoozeCount,
            maxSnoozes = prefs.cachedAlarmMaxSnoozes,
            snoozeMinutes = prefs.cachedAlarmSnoozeMinutes,
            label = customLabel,
            title = title,
            body = body,
            dismissChallenge = DismissChallenge.fromId(prefs.cachedAlarmDismissChallenge),
            isSilenced = false
        )
        _alarmState.value = ringingState

        acquireWakeLock(ringDurationMs + 15_000L)

        startForeground(
            BedtimeAlarmReceiver.NOTIFICATION_ID,
            buildWakeNotification(ringingState)
        )

        // When unlocked & screen is already interactive (or during a Settings test),
        // Android downgrades fullScreenIntent to a heads-up notification; launch Activity directly too.
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isInteractive = pm?.isInteractive == true
        if (isTest || isInteractive) {
            runCatching {
                startActivity(buildFullScreenActivityIntent())
            }
        }

        val vibrate = prefs.cachedAlarmVibrationEnabled
        val gradualMs = if (prefs.cachedAlarmGradualVolume) 20_000L else 0L

        serviceScope.launch {
            val customUriStr = prefs.getCustomAlarmUriNow()
            AlarmSoundController.playTimed(
                context = this@WakeAlarmService,
                kind = AlarmSoundController.ToneKind.ALARM,
                mode = if (isTest) AlarmSoundController.PlaybackMode.TESTING_ALARM else AlarmSoundController.PlaybackMode.ACTIVE_ALARM,
                customUriStr = customUriStr,
                durationMs = ringDurationMs,
                vibrationPattern = if (vibrate) longArrayOf(0, 800, 400, 800, 400, 1200) else null,
                repeatVibration = vibrate,
                gradualVolumeDurationMs = gradualMs,
                onTimeout = {
                    handleRingTimeout(ringingState)
                }
            )
        }
    }

    private fun handleRingTimeout(ringing: WakeAlarmState.Ringing) {
        val prefs = HankyApplication.instance.preferencesManager
        val shouldAutoSnooze = !ringing.isTest &&
            prefs.cachedAlarmAutoSnooze &&
            AlarmScheduleCalculator.canSnooze(ringing.snoozeCount, ringing.maxSnoozes)

        if (shouldAutoSnooze) {
            BedtimeAlarmManager.scheduleSnoozeAlarm(
                context = this,
                snoozeMinutes = ringing.snoozeMinutes,
                nextSnoozeCount = ringing.snoozeCount + 1,
                isTest = false
            )
        } else if (!ringing.isTest) {
            postMissedAlarmNotification(ringing.title)
        }

        _alarmState.value = WakeAlarmState.Idle
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun postMissedAlarmNotification(alarmTitle: String) {
        val wakeFormatted = ActiveHoursCalculator.formatTime(
            HankyApplication.instance.preferencesManager.cachedWakeHour,
            HankyApplication.instance.preferencesManager.cachedWakeMinute
        )
        val title = "Missed Morning Alarm ($wakeFormatted)"
        val body = "\"$alarmTitle\" timed out without dismissal."
        NotificationDispatcher.saveNotificationToDb(
            category = NotificationCategory.WAKE_UP,
            title = title,
            body = body
        )

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            MISSED_ALARM_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, HankyApplication.SUMMARY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(MISSED_ALARM_NOTIFICATION_ID, notification)
    }

    private fun buildFullScreenActivityIntent(): Intent {
        return Intent(this, WakeAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
        }
    }

    private fun buildWakeNotification(state: WakeAlarmState.Ringing): Notification {
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            BedtimeAlarmReceiver.NOTIFICATION_ID,
            buildFullScreenActivityIntent(),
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

        val displayBody = if (state.isSilenced) {
            "Audio silenced · Tap to Snooze or Stop"
        } else {
            state.body
        }

        val builder = NotificationCompat.Builder(this, HankyApplication.BEDTIME_ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(state.title)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)

        if (AlarmScheduleCalculator.canSnooze(state.snoozeCount, state.maxSnoozes)) {
            val snoozeIntent = Intent(this, BedtimeAlarmReceiver::class.java).apply {
                action = BedtimeAlarmReceiver.ACTION_SNOOZE_WAKE_ALARM
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                this,
                BedtimeAlarmReceiver.NOTIFICATION_ID + 11,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_stat_hanky,
                "Snooze ${state.snoozeMinutes}m",
                snoozePendingIntent
            )
        }

        builder.addAction(R.drawable.ic_stat_hanky, "Stop Alarm", dismissPendingIntent)
        return builder.build()
    }

    private fun acquireWakeLock(timeoutMs: Long) {
        releaseWakeLock()
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hanky:WakeAlarmLock").apply {
                setReferenceCounted(false)
                acquire(timeoutMs)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    override fun onDestroy() {
        super.onDestroy()
        _alarmState.value = WakeAlarmState.Idle
        AlarmSoundController.stop(this)
        releaseWakeLock()
        serviceScope.cancel()
    }
}
