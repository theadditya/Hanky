package com.theadditya.hanky.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            // 1. Reschedule daytime inactivity & 2x/day planning reminders
            InactivityReminderManager.scheduleInactivityAlarm(context)
            DailyPlanningReminderManager.scheduleNextPlanningReminder(context)

            // 2. Reschedule morning wake-up alarm & midnight rollover checks
            BedtimeAlarmManager.scheduleWakeAlarm(context)
            MidnightRolloverReceiver.scheduleAll(context)

            // 3. Reschedule midnight streak evaluation
            scheduleMidnightStreakWorker(context)
        }
    }

    private fun scheduleMidnightStreakWorker(context: Context) {
        val currentDate = Calendar.getInstance()
        val dueDate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 0)
        }
        if (dueDate.before(currentDate)) {
            dueDate.add(Calendar.HOUR_OF_DAY, 24)
        }
        val initialDelay = dueDate.timeInMillis - currentDate.timeInMillis

        val midnightWorkRequest = PeriodicWorkRequestBuilder<MidnightStreakWorker>(
            24, TimeUnit.HOURS
        )
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "MidnightStreakEvaluation",
            ExistingPeriodicWorkPolicy.KEEP,
            midnightWorkRequest
        )
    }
}
