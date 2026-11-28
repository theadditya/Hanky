package com.theadditya.hanky.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.repository.HankyRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MidnightStreakWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = HankyApplication.instance
        val repo = app.repository
        val nowTime = LocalTime.now()

        // If WorkManager ran after midnight (00:00..23:44), evaluate yesterday rather than today.
        val targetDate = if (nowTime.hour == 23 && nowTime.minute >= 45) {
            HankyRepository.getTodayDateString()
        } else {
            LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        }

        repo.evaluateStreakForDay(targetDate)
        val rolloverResult = repo.finalizePastDaysIfNeeded()
        if (rolloverResult != null && app.preferencesManager.cachedIsLoggedIn) {
            NotificationDispatcher.postDayRolloverSummary(applicationContext, rolloverResult)
        }
        return Result.success()
    }
}
