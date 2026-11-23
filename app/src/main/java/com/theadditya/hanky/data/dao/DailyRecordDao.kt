package com.theadditya.hanky.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.theadditya.hanky.data.model.DailyRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyRecordDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(record: DailyRecordEntity)

    @Query("SELECT * FROM daily_records WHERE userId = :userId ORDER BY date DESC")
    fun getAllRecords(userId: Long): Flow<List<DailyRecordEntity>>

    @Query("SELECT * FROM daily_records WHERE date = :date AND userId = :userId LIMIT 1")
    suspend fun getRecordForDate(date: String, userId: Long): DailyRecordEntity?

    @Query("SELECT COUNT(*) FROM daily_records WHERE isStreakMaintained = 1 AND userId = :userId")
    fun getTotalSuccessfulDays(userId: Long): Flow<Int>
}
