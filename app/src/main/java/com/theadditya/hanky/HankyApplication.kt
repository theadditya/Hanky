package com.theadditya.hanky

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.theadditya.hanky.data.HankyDatabase
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.data.repository.PreferencesManager

class HankyApplication : Application() {

    companion object {
        const val FOCUS_CHANNEL_ID = "hanky_focus_channel"
        const val REMINDER_CHANNEL_ID = "hanky_reminder_channel_v3"
        const val PLANNING_CHANNEL_ID = "hanky_planning_channel_v2"
        const val PENALTY_CHANNEL_ID = "hanky_penalty_channel_v3"
        const val BEDTIME_ALARM_CHANNEL_ID = "hanky_bedtime_alarm_channel_v2"
        const val SNOOZE_STATUS_CHANNEL_ID = "hanky_snooze_status_channel_v1"
        const val SUMMARY_CHANNEL_ID = "hanky_summary_channel_v1"

        lateinit var instance: HankyApplication
            private set
    }

    lateinit var database: HankyDatabase
        private set

    lateinit var preferencesManager: PreferencesManager
        private set

    lateinit var repository: HankyRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        database = HankyDatabase.getDatabase(this)
        preferencesManager = PreferencesManager(this)
        repository = HankyRepository(database, preferencesManager)
        com.theadditya.hanky.service.NotificationCopyRegistry.init(this)

        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            // Clean up legacy channels whose immutable sound/name settings were replaced
            listOf(
                "hanky_reminder_channel",
                "hanky_reminder_channel_v2",
                "hanky_planning_channel",
                "hanky_penalty_channel",
                "hanky_penalty_channel_v2",
                "hanky_bedtime_alarm_channel"
            ).forEach { legacyId ->
                runCatching { notificationManager.deleteNotificationChannel(legacyId) }
            }

            // 1. Live Focus Session Channel (silent ongoing status bar timer)
            val focusChannel = NotificationChannel(
                FOCUS_CHANNEL_ID,
                "Live Focus Session",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live timer, task progress, and remaining active hours"
                setShowBadge(false)
            }

            // 2. Focus Nudges & Inactivity Channel (audio/vibration handled by AlarmSoundController)
            val reminderChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Focus Nudges & Inactivity",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Interactive reminders when unfinished daily tasks are waiting"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            // 3. Daily Planning Reminders Channel (audio handled by AlarmSoundController)
            val planningChannel = NotificationChannel(
                PLANNING_CHANNEL_ID,
                "Daily Planning Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Twice-daily gentle nudges when no tasks have been planned yet"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            // 4. Distraction Guard Alerts Channel (audio handled by AlarmSoundController)
            val penaltyChannel = NotificationChannel(
                PENALTY_CHANNEL_ID,
                "Distraction Guard Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant alerts when a blocked distraction app pauses your session"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            // 5. Morning Wake-Up Alarm Channel (audio/vibration handled by WakeAlarmService)
            val bedtimeAlarmChannel = NotificationChannel(
                BEDTIME_ALARM_CHANNEL_ID,
                "Morning Wake-Up Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled wake-up alarm at the end of your sleep window"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            // 6. Snooze Countdown Status Channel (silent ongoing status when snoozed)
            val snoozeStatusChannel = NotificationChannel(
                SNOOZE_STATUS_CHANNEL_ID,
                "Alarm Snooze Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing countdown when your morning alarm is snoozed"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            // 7. Milestones & Daily Rollover Summary Channel
            val summaryChannel = NotificationChannel(
                SUMMARY_CHANNEL_ID,
                "Milestones & Daily Summary",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "80% target milestones, streak alerts, and day-end summaries"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            notificationManager.createNotificationChannels(
                listOf(
                    focusChannel,
                    reminderChannel,
                    planningChannel,
                    penaltyChannel,
                    bedtimeAlarmChannel,
                    snoozeStatusChannel,
                    summaryChannel
                )
            )
        }
    }
}
