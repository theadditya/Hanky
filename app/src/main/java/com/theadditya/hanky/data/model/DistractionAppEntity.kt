package com.theadditya.hanky.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "distraction_apps")
data class DistractionAppEntity(
    @PrimaryKey
    val packageName: String,
    val appName: String,
    val isBlocked: Boolean = true
)
