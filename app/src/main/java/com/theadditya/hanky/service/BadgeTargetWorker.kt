package com.theadditya.hanky.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.util.ActiveHoursCalculator
import java.util.Calendar

/**
 * Periodic worker that keeps badge progress up-to-date and dispatches
 * at most one badge-target motivation notification every 5 days during daytime hours.
 */
class BadgeTargetWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = HankyApplication.instance
        val prefs = app.preferencesManager
        val repo = app.repository

        if (!prefs.cachedIsLoggedIn || !prefs.isInactivityReminderEnabledNow()) {
            return Result.success()
        }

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
            return Result.success()
        }

        repo.evaluateAndPersistBadges(suppressNotifications = true)
        repo.checkAndPostPeriodicBadgeTarget(applicationContext)
        return Result.success()
    }
}
