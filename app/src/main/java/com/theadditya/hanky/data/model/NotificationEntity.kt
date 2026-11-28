package com.theadditya.hanky.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["userId", "createdAt"])
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long = 0L,
    val category: String,
    val title: String,
    val body: String,
    val relatedActivityId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
