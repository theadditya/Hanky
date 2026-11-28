package com.theadditya.hanky.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.theadditya.hanky.data.model.DistractionAppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DistractionAppDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertApps(apps: List<DistractionAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateApp(app: DistractionAppEntity)

    @Query("SELECT * FROM distraction_apps ORDER BY isBlocked DESC, appName COLLATE NOCASE ASC")
    fun getAllApps(): Flow<List<DistractionAppEntity>>

    @Query("UPDATE distraction_apps SET isBlocked = :isBlocked WHERE packageName = :packageName")
    suspend fun updateAppBlockedStatus(packageName: String, isBlocked: Boolean)

    @Query("SELECT packageName FROM distraction_apps WHERE isBlocked = 1")
    suspend fun getBlockedPackageNames(): List<String>

    @Query("SELECT packageName FROM distraction_apps WHERE isBlocked = 1")
    fun getBlockedPackageNamesFlow(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM distraction_apps")
    suspend fun getAppCount(): Int

    @Query("DELETE FROM distraction_apps WHERE packageName = :packageName")
    suspend fun deleteApp(packageName: String)
}
