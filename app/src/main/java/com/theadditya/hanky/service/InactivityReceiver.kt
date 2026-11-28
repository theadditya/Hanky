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
import com.theadditya.hanky.data.repository.HankyRepository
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
        const val ACTION_DISMISS_INACTIVITY_ALERT = "com.theadditya.hanky.ACTION_DISMISS_INACTIVITY_ALERT"
        const val ACTION_SNOOZE_INACTIVITY_ALERT = "com.theadditya.hanky.ACTION_SNOOZE_INACTIVITY_ALERT"
        const val NOTIFICATION_ID = 3001
        private const val CHIME_DURATION_MS = 6_000L

        fun stopActiveRingtone(context: Context? = null) {
            AlarmSoundController.stop(context)
            if (context != null) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DISMISS_INACTIVITY_ALERT -> {
                stopActiveRingtone(context)
                return
            }
            ACTION_SNOOZE_INACTIVITY_ALERT -> {
                stopActiveRingtone(context)
                InactivityReminderManager.snoozeInactivityAlarm(context, minutes = 15)
                return
            }
        }

        val isTest = intent.action == ACTION_TEST_CHIME
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            var playedChime = false
            try {
                val app = HankyApplication.instance
                val prefs = app.preferencesManager
                val repo = app.repository

                if (isTest) {
                    val todayTasks = runCatching {
                        repo.getActivitiesForDateSync(HankyRepository.getTodayDateString())
                    }.getOrDefault(emptyList())
                    val unfinished = todayTasks.filter { !it.isCompleted && it.remainingSeconds > 0 }
                    val sampleTask = unfinished.firstOrNull()
                    fireInactivityNotificationAndRingtone(
                        context = context,
                        topTaskId = sampleTask?.id ?: -1L,
                        topTaskTitle = sampleTask?.title ?: "Deep Work Sprint",
                        unfinishedCount = unfinished.size.coerceAtLeast(1),
                        isTest = true
                    )
                    playedChime = true
                    return@launch
                }

                // 1. Check user enabled & logged in
                val isLoggedIn = runCatching { prefs.isLoggedIn.first() }.getOrDefault(prefs.cachedIsLoggedIn)
                if (!isLoggedIn || !prefs.isInactivityReminderEnabledNow()) {
                    InactivityReminderManager.cancelInactivityAlarm(context)
                    return@launch
                }

                // 2. Check if user is actively focusing right now
                val focusState = FocusForegroundService.serviceState.value
                if (focusState is FocusForegroundService.FocusState.Running && !focusState.isPaused) {
                    InactivityReminderManager.scheduleInactivityAlarm(context)
                    return@launch
                }

                // 3. Check waking hours (do not ring alarm while the user is sleeping)
                val cal = Calendar.getInstance()
                val isSleeping = ActiveHoursCalculator.isWithinBedtime(
                    nowHour = cal.get(Calendar.HOUR_OF_DAY),
                    nowMinute = cal.get(Calendar.MINUTE),
                    bedHour = prefs.cachedBedtimeHour,
                    bedMinute = prefs.cachedBedtimeMinute,
                    wakeHour = prefs.cachedWakeHour,
                    wakeMinute = prefs.cachedWakeMinute
                )
                if (isSleeping) {
                    InactivityReminderManager.scheduleInactivityAlarm(context)
                    return@launch
                }

                // 4. Three-way task check:
                // - 0 tasks added today -> handled by DailyPlanningReminderManager (max 2x/day)
                // - All tasks done -> stay silent
                // - Unfinished tasks > 0 -> fire interactive nudge + chime
                val todayTasks = repo.getActivitiesForDateSync(HankyRepository.getTodayDateString())
                val unfinished = todayTasks.filter { !it.isCompleted && it.remainingSeconds > 0 }
                if (todayTasks.isEmpty() || unfinished.isEmpty()) {
                    InactivityReminderManager.scheduleInactivityAlarm(context)
                    return@launch
                }

                val topTask = unfinished.first()
                fireInactivityNotificationAndRingtone(
                    context = context,
                    topTaskId = topTask.id,
                    topTaskTitle = topTask.title,
                    unfinishedCount = unfinished.size,
                    isTest = false
                )
                playedChime = true
                InactivityReminderManager.scheduleInactivityAlarm(context)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                // Keep BroadcastReceiver alive until playback stops or finishes naturally (max ~6.3s)
                if (playedChime) {
                    AlarmSoundController.awaitPlaybackEnd(CHIME_DURATION_MS + 300L)
                }
                pendingResult.finish()
            }
        }
    }

    private fun fireInactivityNotificationAndRingtone(
        context: Context,
        topTaskId: Long,
        topTaskTitle: String,
        unfinishedCount: Int,
        isTest: Boolean
    ) {
        val prefs = HankyApplication.instance.preferencesManager
        val customNotificationUri = prefs.getCustomNotificationUriNow()

        // 1. Single-source notification tone + vibration via AlarmSoundController
        AlarmSoundController.playTimed(
            context = context,
            kind = AlarmSoundController.ToneKind.NOTIFICATION,
            mode = if (isTest) AlarmSoundController.PlaybackMode.TESTING_NOTIFICATION else AlarmSoundController.PlaybackMode.ACTIVE_NOTIFICATION,
            customUriStr = customNotificationUri,
            durationMs = CHIME_DURATION_MS,
            vibrationPattern = longArrayOf(0, 500, 250, 500)
        )

        // 2. Context-aware persona copy
        val activeHours = ActiveHoursCalculator.calculate(
            wakeHour = prefs.cachedWakeHour,
            wakeMinute = prefs.cachedWakeMinute,
            bedtimeHour = prefs.cachedBedtimeHour,
            bedtimeMinute = prefs.cachedBedtimeMinute
        )
        val persona = prefs.getCurrentNotificationPersona()
        val copy = NotificationCopyRegistry.getInactivityCopy(
            persona = persona,
            taskTitle = topTaskTitle,
            unfinishedCount = unfinishedCount,
            remainingDayText = activeHours.shortDisplayText
        )

        // 3. Interactive actions & deep-linking
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_DISMISS_ALARMS, true)
            if (topTaskId > 0L) {
                putExtra(MainActivity.EXTRA_NAVIGATE_ACTIVITY_ID, topTaskId)
            }
        }
        val startPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, InactivityReceiver::class.java).apply {
            action = ACTION_SNOOZE_INACTIVITY_ALERT
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID + 1,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, InactivityReceiver::class.java).apply {
            action = ACTION_DISMISS_INACTIVITY_ALERT
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID + 2,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) "Preview · ${copy.title}" else copy.title
        if (!isTest) {
            NotificationDispatcher.saveNotificationToDb(
                category = NotificationCategory.INACTIVITY,
                title = title,
                body = copy.body,
                relatedActivityId = if (topTaskId > 0L) topTaskId else null
            )
        }
        val startActionLabel = if (topTaskId > 0L) {
            val shortName = if (topTaskTitle.length > 14) topTaskTitle.take(13) + "…" else topTaskTitle
            "Start $shortName"
        } else {
            "Open Tasks"
        }

        val notification = NotificationCompat.Builder(context, HankyApplication.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(title)
            .setContentText(copy.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(startPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_stat_hanky, startActionLabel, startPendingIntent)
            .addAction(R.drawable.ic_stat_hanky, "Snooze 15m", snoozePendingIntent)
            .addAction(R.drawable.ic_stat_hanky, "Dismiss", dismissPendingIntent)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.notify(NOTIFICATION_ID, notification)
    }
}
