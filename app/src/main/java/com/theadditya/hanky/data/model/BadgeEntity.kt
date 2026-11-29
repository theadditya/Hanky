package com.theadditya.hanky.data.model

import androidx.room.Entity

@Entity(
    tableName = "user_badges",
    primaryKeys = ["userId", "badgeId"]
)
data class BadgeEntity(
    val userId: Long,
    val badgeId: String,
    val unlockedAt: Long,
    val snapshotText: String,
    val isSeen: Boolean = false,
    val isNotified: Boolean = false
)
