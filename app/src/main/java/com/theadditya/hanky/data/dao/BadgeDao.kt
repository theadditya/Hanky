package com.theadditya.hanky.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.theadditya.hanky.data.model.BadgeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BadgeDao {
    @Query("SELECT * FROM user_badges WHERE userId = :userId ORDER BY unlockedAt DESC")
    fun getBadgesForUser(userId: Long): Flow<List<BadgeEntity>>

    @Query("SELECT * FROM user_badges WHERE userId = :userId ORDER BY unlockedAt DESC")
    suspend fun getBadgesForUserSync(userId: Long): List<BadgeEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnore(badges: List<BadgeEntity>)

    @Query("UPDATE user_badges SET isSeen = 1 WHERE userId = :userId AND isSeen = 0")
    suspend fun markAllSeen(userId: Long)

    @Query("UPDATE user_badges SET isNotified = 1 WHERE userId = :userId AND badgeId IN (:badgeIds)")
    suspend fun markNotified(userId: Long, badgeIds: List<String>)
}
