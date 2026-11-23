package com.theadditya.hanky

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.theadditya.hanky.data.HankyDatabase
import com.theadditya.hanky.data.repository.HankyRepository
import com.theadditya.hanky.data.repository.PreferencesManager

class HankyApplication : Application() {

    companion object {
        const val FOCUS_CHANNEL_ID = "hanky_focus_channel"
        const val REMINDER_CHANNEL_ID = "hanky_reminder_channel_v2"
        const val PENALTY_CHANNEL_ID = "hanky_penalty_channel"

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

        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            // Clean up legacy channel without alarm sound
            try {
                notificationManager.deleteNotificationChannel("hanky_reminder_channel")
            } catch (ignored: Exception) {}

            // 1. Ongoing Focus & Daily Active Hours Channel
            val focusChannel = NotificationChannel(
                FOCUS_CHANNEL_ID,
                "Ongoing Focus & Day Countdown",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows remaining active day hours and live running task timer"
                setShowBadge(false)
            }

            // 2. Hourly Inactivity Chime Channel (Strong ringtone & vibration)
            val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val alarmAudioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            val reminderChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Hourly Inactivity Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Chimes every 60 minutes with strong ringtone if you are inactive during waking hours"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 400, 800, 400, 1200)
                setSound(alarmSoundUri, alarmAudioAttributes)
            }

            // 3. Distraction Penalty Channel
            val penaltyChannel = NotificationChannel(
                PENALTY_CHANNEL_ID,
                "Distraction Penalty Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a distraction app is opened with penalty added"
                enableVibration(true)
            }

            notificationManager.createNotificationChannels(
                listOf(focusChannel, reminderChannel, penaltyChannel)
            )
        }
    }
}
