package com.theadditya.hanky.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.theadditya.hanky.data.model.ActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(activity: ActivityEntity): Long

    @Query("SELECT * FROM activities WHERE date = :date AND userId = :userId ORDER BY id ASC")
    fun getActivitiesForDate(date: String, userId: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE date = :date AND userId = :userId")
    suspend fun getActivitiesForDateSync(date: String, userId: Long): List<ActivityEntity>

    @Query("SELECT * FROM activities WHERE id = :id LIMIT 1")
    fun getActivityById(id: Long): Flow<ActivityEntity?>

    @Query("SELECT * FROM activities WHERE id = :id LIMIT 1")
    suspend fun getActivityByIdSync(id: Long): ActivityEntity?

    @Query("UPDATE activities SET elapsedSeconds = :elapsedSeconds, penaltySeconds = :penaltySeconds WHERE id = :id")
    suspend fun updateProgress(id: Long, elapsedSeconds: Long, penaltySeconds: Long)

    @Query("UPDATE activities SET penaltySeconds = penaltySeconds + :penaltySeconds WHERE id = :id")
    suspend fun addPenalty(id: Long, penaltySeconds: Long)

    @Query("UPDATE activities SET isCompleted = 1 WHERE id = :id")
    suspend fun markCompleted(id: Long)

    @Query("SELECT * FROM activities WHERE isCompleted = 1 AND userId = :userId ORDER BY date DESC, id DESC")
    fun getAllCompletedActivities(userId: Long): Flow<List<ActivityEntity>>
}
