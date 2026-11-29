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

    @Query("UPDATE activities SET isCompleted = 1, status = 'COMPLETED', closedAt = :closedAt WHERE id = :id AND date = :expectedDate AND status != 'INCOMPLETE'")
    suspend fun markCompleted(id: Long, expectedDate: String, closedAt: Long): Int

    @Query("SELECT * FROM activities WHERE userId = :userId AND date < :todayDate AND isCompleted = 0 AND status != 'INCOMPLETE' ORDER BY date ASC, id ASC")
    suspend fun getUnclosedPastActivities(todayDate: String, userId: Long): List<ActivityEntity>

    @Query("SELECT DISTINCT date FROM activities WHERE userId = :userId AND date < :todayDate ORDER BY date ASC")
    suspend fun getPastActivityDates(todayDate: String, userId: Long): List<String>

    @Query("UPDATE activities SET status = 'INCOMPLETE', closedAt = :closedAt WHERE userId = :userId AND date < :todayDate AND isCompleted = 0 AND status != 'INCOMPLETE'")
    suspend fun markIncompleteForPastDates(todayDate: String, userId: Long, closedAt: Long): Int

    @Query("SELECT * FROM activities WHERE isCompleted = 1 AND userId = :userId ORDER BY date DESC, id DESC")
    fun getAllCompletedActivities(userId: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE userId = :userId AND (isCompleted = 1 OR status = 'INCOMPLETE' OR date < :todayDate) ORDER BY date DESC, id DESC")
    fun getHistoryActivities(todayDate: String, userId: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE userId = :userId ORDER BY date ASC, id ASC")
    fun getAllActivitiesForUser(userId: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE userId = :userId ORDER BY date ASC, id ASC")
    suspend fun getAllActivitiesForUserSync(userId: Long): List<ActivityEntity>
}
