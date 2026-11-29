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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Fires at most twice per day when the user has 0 tasks planned for today.
 */
class DailyPlanningReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PLANNING_CHECK = "com.theadditya.hanky.ACTION_PLANNING_CHECK"
        const val ACTION_DISMISS_PLANNING = "com.theadditya.hanky.ACTION_DISMISS_PLANNING"
        const val ACTION_TEST_PLANNING = "com.theadditya.hanky.ACTION_TEST_PLANNING"
        const val EXTRA_SLOT_INDEX = "EXTRA_SLOT_INDEX"
        const val NOTIFICATION_ID = 3010
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DISMISS_PLANNING) {
            AlarmSoundController.stop(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIFICATION_ID)
            return
        }

        val isTest = intent.action == ACTION_TEST_PLANNING
        val slotIndex = intent.getIntExtra(EXTRA_SLOT_INDEX, 0)
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            var playedTone = false
            try {
                val app = HankyApplication.instance
                val prefs = app.preferencesManager
                val repo = app.repository

                if (isTest) {
                    val streak = runCatching { prefs.currentStreak.first() }.getOrDefault(0)
                    postPlanningNotification(context, isMorningSlot = true, streakDays = streak, isTest = true)
                    playedTone = true
                    return@launch
                }

                // Always schedule next slot first
                DailyPlanningReminderManager.scheduleNextPlanningReminder(context)

                val isLoggedIn = runCatching { prefs.isLoggedIn.first() }.getOrDefault(prefs.cachedIsLoggedIn)
                if (!isLoggedIn || !prefs.isInactivityReminderEnabledNow()) return@launch

                val cal = Calendar.getInstance()
                val isSleeping = ActiveHoursCalculator.isWithinBedtime(
                    nowHour = cal.get(Calendar.HOUR_OF_DAY),
                    nowMinute = cal.get(Calendar.MINUTE),
                    bedHour = prefs.cachedBedtimeHour,
                    bedMinute = prefs.cachedBedtimeMinute,
                    wakeHour = prefs.cachedWakeHour,
                    wakeMinute = prefs.cachedWakeMinute
                )
                if (isSleeping) return@launch

                repo.evaluateAndPersistBadges(suppressNotifications = true)
                repo.checkAndPostPeriodicBadgeTarget(context)

                if (!DailyPlanningReminderManager.canSendAnotherToday(context, slotIndex)) return@launch

                val todayTasks = repo.getActivitiesForDateSync(HankyRepository.getTodayDateString())
                if (todayTasks.isNotEmpty()) {
                    // User already added tasks today — stay silent
                    return@launch
                }

                val streak = runCatching { prefs.currentStreak.first() }.getOrDefault(0)
                DailyPlanningReminderManager.recordPlanningReminderSent(context, slotIndex)
                postPlanningNotification(
                    context = context,
                    isMorningSlot = (slotIndex == 0),
                    streakDays = streak,
                    isTest = false
                )
                playedTone = true
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                if (playedTone) {
                    AlarmSoundController.awaitPlaybackEnd(5_300L)
                }
                pendingResult.finish()
            }
        }
    }

    private fun postPlanningNotification(
        context: Context,
        isMorningSlot: Boolean,
        streakDays: Int,
        isTest: Boolean
    ) {
        val prefs = HankyApplication.instance.preferencesManager
        AlarmSoundController.playTimed(
            context = context,
            kind = AlarmSoundController.ToneKind.NOTIFICATION,
            mode = if (isTest) AlarmSoundController.PlaybackMode.TESTING_NOTIFICATION else AlarmSoundController.PlaybackMode.ACTIVE_NOTIFICATION,
            customUriStr = prefs.getCustomNotificationUriNow(),
            durationMs = 5_000L,
            vibrationPattern = longArrayOf(0, 250, 150, 250)
        )
        val persona = prefs.getCurrentNotificationPersona()
        val copy = NotificationCopyRegistry.getZeroTaskPlanningCopy(
            persona = persona,
            isMorningSlot = isMorningSlot,
            streakDays = streakDays
        )

        val planIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_ADD_TASK, true)
        }
        val planPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            planIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, DailyPlanningReceiver::class.java).apply {
            action = ACTION_DISMISS_PLANNING
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) "Preview · ${copy.title}" else copy.title
        if (!isTest) {
            NotificationDispatcher.saveNotificationToDb(
                category = NotificationCategory.ZERO_TASK_PLANNING,
                title = title,
                body = copy.body
            )
        }

        val notification = NotificationCompat.Builder(context, HankyApplication.PLANNING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(title)
            .setContentText(copy.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(planPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_stat_hanky, "Add Task", planPendingIntent)
            .addAction(R.drawable.ic_stat_hanky, "Dismiss", dismissPendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, notification)
    }
}
