package com.theadditya.hanky.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.theadditya.hanky.data.model.InfractionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InfractionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(infraction: InfractionEntity)

    @Query("SELECT * FROM infractions WHERE activityId = :activityId AND userId = :userId ORDER BY timestamp DESC")
    fun getInfractionsForActivity(activityId: Long, userId: Long): Flow<List<InfractionEntity>>

    @Query("SELECT * FROM infractions WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAllInfractions(userId: Long): Flow<List<InfractionEntity>>
}
