package com.theadditya.hanky.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "infractions",
    indices = [
        Index(value = ["userId", "activityId"])
    ]
)
data class InfractionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long = 0L,
    val activityId: Long,
    val activityTitle: String,
    val packageName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val penaltyMinutesAdded: Int = 30
)
