package com.theadditya.hanky.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.MainActivity
import com.theadditya.hanky.R
import com.theadditya.hanky.data.repository.HankyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Centralizes diversified notification dispatch and persists every delivered notification
 * into Room so users have a complete saved notification log.
 */
object NotificationDispatcher {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private const val GOAL_80_NOTIFICATION_ID = 3020
    private const val ROLLOVER_NOTIFICATION_ID = 3021
    private const val STREAK_RISK_NOTIFICATION_ID = 3022
    private const val WIND_DOWN_NOTIFICATION_ID = 3023
    private const val BADGE_TARGET_NOTIFICATION_ID = 3024
    private const val FIVE_DAYS_MILLIS = 5L * 24L * 60L * 60L * 1000L

    fun saveNotificationToDb(
        category: NotificationCategory,
        title: String,
        body: String,
        relatedActivityId: Long? = null
    ) {
        scope.launch {
            runCatching {
                HankyApplication.instance.repository.saveNotification(
                    category = category.name,
                    title = title,
                    body = body,
                    relatedActivityId = relatedActivityId
                )
            }
        }
    }

    fun recordTaskCompleted(title: String, elapsedMinutes: Long, activityId: Long) {
        val copy = NotificationCopyRegistry.getTaskCompletedCopy(
            persona = NotificationPersona.DYNAMIC_SHUFFLE,
            taskTitle = title,
            elapsedMinutes = elapsedMinutes
        )
        saveNotificationToDb(
            category = NotificationCategory.TASK_COMPLETED,
            title = copy.title,
            body = copy.body,
            relatedActivityId = activityId
        )
    }

    fun postGoal80Reached(
        context: Context,
        completedPct: Int,
        streakDays: Int
    ) {
        val app = HankyApplication.instance
        val today = HankyRepository.getTodayDateString()
        if (!app.preferencesManager.tryClaimDailyNotificationSlot("goal80", today)) return

        val copy = NotificationCopyRegistry.getGoal80ReachedCopy(
            persona = NotificationPersona.DYNAMIC_SHUFFLE,
            completedPct = completedPct,
            streakDays = streakDays
        )
        saveNotificationToDb(NotificationCategory.GOAL_80_REACHED, copy.title, copy.body)

        postSimpleNotification(
            context = context,
            channelId = HankyApplication.SUMMARY_CHANNEL_ID,
            notificationId = GOAL_80_NOTIFICATION_ID,
            title = copy.title,
            body = copy.body,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            category = NotificationCompat.CATEGORY_STATUS
        )
    }

    fun postDayRolloverSummary(
        context: Context,
        result: HankyRepository.RolloverResult
    ) {
        val app = HankyApplication.instance
        if (!app.preferencesManager.tryClaimDailyNotificationSlot("rollover_${result.finalizedDate}", result.finalizedDate)) {
            return
        }

        val copy = NotificationCopyRegistry.getDayRolloverSummaryCopy(
            persona = NotificationPersona.DYNAMIC_SHUFFLE,
            dateLabel = result.finalizedDate,
            completionPct = result.completionPct,
            incompleteCount = result.incompleteCount,
            isStreakMaintained = result.isStreakMaintained,
            newStreak = result.newStreak
        )
        saveNotificationToDb(NotificationCategory.DAY_ROLLOVER_SUMMARY, copy.title, copy.body)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_HISTORY, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            ROLLOVER_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, HankyApplication.SUMMARY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(copy.title)
            .setContentText(copy.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_stat_hanky, "View History", pi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(ROLLOVER_NOTIFICATION_ID, notification)
    }

    fun postStreakAtRisk(
        context: Context,
        currentPct: Int,
        unfinishedCount: Int,
        timeUntilMidnightText: String
    ) {
        val app = HankyApplication.instance
        val today = HankyRepository.getTodayDateString()
        if (!app.preferencesManager.tryClaimDailyNotificationSlot("streak_risk", today)) return

        val copy = NotificationCopyRegistry.getStreakAtRiskCopy(
            persona = NotificationPersona.DYNAMIC_SHUFFLE,
            currentPct = currentPct,
            unfinishedCount = unfinishedCount,
            timeUntilMidnightText = timeUntilMidnightText
        )
        saveNotificationToDb(NotificationCategory.STREAK_AT_RISK, copy.title, copy.body)

        AlarmSoundController.playTimed(
            context = context,
            kind = AlarmSoundController.ToneKind.NOTIFICATION,
            mode = AlarmSoundController.PlaybackMode.ACTIVE_NOTIFICATION,
            customUriStr = app.preferencesManager.getCustomNotificationUriNow(),
            durationMs = 4_500L,
            vibrationPattern = longArrayOf(0, 300, 150, 300)
        )

        postSimpleNotification(
            context = context,
            channelId = HankyApplication.REMINDER_CHANNEL_ID,
            notificationId = STREAK_RISK_NOTIFICATION_ID,
            title = copy.title,
            body = copy.body,
            priority = NotificationCompat.PRIORITY_HIGH,
            category = NotificationCompat.CATEGORY_REMINDER
        )
    }

    fun postBedtimeWindDown(
        context: Context,
        bedtimeFormatted: String,
        unfinishedCount: Int
    ) {
        val app = HankyApplication.instance
        val today = HankyRepository.getTodayDateString()
        if (!app.preferencesManager.tryClaimDailyNotificationSlot("wind_down", today)) return

        val copy = NotificationCopyRegistry.getBedtimeWindDownCopy(
            persona = NotificationPersona.DYNAMIC_SHUFFLE,
            bedtimeFormatted = bedtimeFormatted,
            unfinishedCount = unfinishedCount
        )
        saveNotificationToDb(NotificationCategory.BEDTIME_WIND_DOWN, copy.title, copy.body)

        postSimpleNotification(
            context = context,
            channelId = HankyApplication.PLANNING_CHANNEL_ID,
            notificationId = WIND_DOWN_NOTIFICATION_ID,
            title = copy.title,
            body = copy.body,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            category = NotificationCompat.CATEGORY_REMINDER
        )
    }

    fun postBadgeUnlocked(
        context: Context,
        badgeId: String,
        badgeTitle: String,
        snapshotText: String
    ) {
        val copy = NotificationCopyRegistry.getBadgeUnlockedCopy(
            persona = NotificationPersona.DYNAMIC_SHUFFLE,
            badgeTitle = badgeTitle,
            snapshotText = snapshotText
        )
        saveNotificationToDb(NotificationCategory.BADGE_UNLOCKED, copy.title, copy.body)

        val notificationId = 3100 + (badgeId.hashCode() and 0x0FFF)
        postSimpleNotification(
            context = context,
            channelId = HankyApplication.SUMMARY_CHANNEL_ID,
            notificationId = notificationId,
            title = copy.title,
            body = copy.body,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            category = NotificationCompat.CATEGORY_STATUS
        )
    }

    fun postBadgeTarget(
        context: Context,
        badgeTitle: String,
        progressLabel: String,
        criteriaHint: String
    ): Boolean {
        val app = HankyApplication.instance
        if (!app.preferencesManager.tryClaimIntervalNotificationSlot("badge_target", FIVE_DAYS_MILLIS)) {
            return false
        }

        val copy = NotificationCopyRegistry.getBadgeTargetCopy(
            persona = NotificationPersona.DYNAMIC_SHUFFLE,
            badgeTitle = badgeTitle,
            progressLabel = progressLabel,
            criteriaHint = criteriaHint
        )
        saveNotificationToDb(NotificationCategory.BADGE_TARGET, copy.title, copy.body)

        postSimpleNotification(
            context = context,
            channelId = HankyApplication.PLANNING_CHANNEL_ID,
            notificationId = BADGE_TARGET_NOTIFICATION_ID,
            title = copy.title,
            body = copy.body,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            category = NotificationCompat.CATEGORY_REMINDER
        )
        return true
    }

    private fun postSimpleNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        priority: Int,
        category: String
    ) {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_hanky)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setCategory(category)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(notificationId, notification)
    }
}
