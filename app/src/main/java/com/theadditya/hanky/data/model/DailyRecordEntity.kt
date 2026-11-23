package com.theadditya.hanky.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_records",
    primaryKeys = ["date", "userId"]
)
data class DailyRecordEntity(
    val date: String, // YYYY-MM-DD
    val userId: Long = 0L,
    val totalTargetSeconds: Long,
    val totalElapsedSeconds: Long,
    val isStreakMaintained: Boolean,
    val activityCount: Int
) {
    val completionPercentage: Int
        get() = if (totalTargetSeconds > 0) {
            ((totalElapsedSeconds.toDouble() / totalTargetSeconds.toDouble()) * 100).toInt()
        } else 0
}
