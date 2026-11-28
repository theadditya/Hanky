package com.theadditya.hanky.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "activities",
    indices = [
        Index(value = ["userId", "date"]),
        Index(value = ["userId", "status", "date"])
    ]
)
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long = 0L,
    val title: String,
    val targetSeconds: Long,
    val elapsedSeconds: Long = 0L,
    val penaltySeconds: Long = 0L,
    val isCompleted: Boolean = false,
    val date: String, // format YYYY-MM-DD
    val createdAt: Long = System.currentTimeMillis(),
    val requiresOffline: Boolean = false,
    val category: String = "General",
    val penaltyMinutesPerInfraction: Int = 30,
    val status: String = STATUS_PENDING,
    val closedAt: Long? = null
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_INCOMPLETE = "INCOMPLETE"
    }

    val isIncomplete: Boolean
        get() = status == STATUS_INCOMPLETE

    fun isExpiredForDate(todayDate: String): Boolean {
        return !isCompleted && (status == STATUS_INCOMPLETE || date < todayDate)
    }

    val totalRequiredSeconds: Long
        get() = targetSeconds + penaltySeconds

    val remainingSeconds: Long
        get() = (totalRequiredSeconds - elapsedSeconds).coerceAtLeast(0L)

    val progressFraction: Float
        get() = if (totalRequiredSeconds > 0) {
            (elapsedSeconds.toFloat() / totalRequiredSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
}
