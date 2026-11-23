package com.theadditya.hanky.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["username"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val email: String,
    val username: String,
    val passwordHash: String,
    val profilePictureUri: String? = null, // Content URI or avatar preset name (e.g. "avatar_fire")
    val pronouns: String = "They/Them",
    val age: Int = 21,
    val bio: String = "Relentless execution. No distractions.",
    val primaryGoal: String = "Deep Work & Coding",
    val dailyTargetHours: Float = 6.0f,
    val accountabilityPartnerEmail: String = "",
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
