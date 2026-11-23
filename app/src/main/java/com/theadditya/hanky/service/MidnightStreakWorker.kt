package com.theadditya.hanky.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.repository.HankyRepository

class MidnightStreakWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = HankyApplication.instance.repository
        val today = HankyRepository.getTodayDateString()
        repo.evaluateStreakForDay(today)
        return Result.success()
    }
}
