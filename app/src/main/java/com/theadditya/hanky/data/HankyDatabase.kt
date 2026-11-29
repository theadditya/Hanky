package com.theadditya.hanky.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.theadditya.hanky.data.dao.ActivityDao
import com.theadditya.hanky.data.dao.BadgeDao
import com.theadditya.hanky.data.dao.DailyRecordDao
import com.theadditya.hanky.data.dao.DistractionAppDao
import com.theadditya.hanky.data.dao.InfractionDao
import com.theadditya.hanky.data.dao.NotificationDao
import com.theadditya.hanky.data.dao.UserDao
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.model.BadgeEntity
import com.theadditya.hanky.data.model.DailyRecordEntity
import com.theadditya.hanky.data.model.DistractionAppEntity
import com.theadditya.hanky.data.model.InfractionEntity
import com.theadditya.hanky.data.model.NotificationEntity
import com.theadditya.hanky.data.model.UserEntity

@Database(
    entities = [
        ActivityEntity::class,
        DailyRecordEntity::class,
        DistractionAppEntity::class,
        InfractionEntity::class,
        UserEntity::class,
        NotificationEntity::class,
        BadgeEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class HankyDatabase : RoomDatabase() {
    abstract fun activityDao(): ActivityDao
    abstract fun dailyRecordDao(): DailyRecordDao
    abstract fun distractionAppDao(): DistractionAppDao
    abstract fun infractionDao(): InfractionDao
    abstract fun userDao(): UserDao
    abstract fun notificationDao(): NotificationDao
    abstract fun badgeDao(): BadgeDao

    companion object {
        @Volatile
        private var INSTANCE: HankyDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE activities ADD COLUMN requiresOffline INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE activities ADD COLUMN category TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE activities ADD COLUMN penaltyMinutesPerInfraction INTEGER NOT NULL DEFAULT 30")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `users` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `email` TEXT NOT NULL,
                        `username` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `profilePictureUri` TEXT,
                        `pronouns` TEXT NOT NULL DEFAULT 'They/Them',
                        `age` INTEGER NOT NULL DEFAULT 21,
                        `bio` TEXT NOT NULL DEFAULT 'Relentless execution. No distractions.',
                        `primaryGoal` TEXT NOT NULL DEFAULT 'Deep Work & Coding',
                        `dailyTargetHours` REAL NOT NULL DEFAULT 6.0,
                        `accountabilityPartnerEmail` TEXT NOT NULL DEFAULT '',
                        `createdAt` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_username` ON `users` (`username`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE activities ADD COLUMN status TEXT NOT NULL DEFAULT 'PENDING'")
                db.execSQL("ALTER TABLE activities ADD COLUMN closedAt INTEGER")
                db.execSQL("UPDATE activities SET status = 'COMPLETED' WHERE isCompleted = 1")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notifications` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL DEFAULT 0,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `relatedActivityId` INTEGER,
                        `createdAt` INTEGER NOT NULL DEFAULT 0,
                        `isRead` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_userId_createdAt` ON `notifications` (`userId`, `createdAt`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_activities_userId_date` ON `activities` (`userId`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_activities_userId_status_date` ON `activities` (`userId`, `status`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_infractions_userId_activityId` ON `infractions` (`userId`, `activityId`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_badges` (
                        `userId` INTEGER NOT NULL,
                        `badgeId` TEXT NOT NULL,
                        `unlockedAt` INTEGER NOT NULL,
                        `snapshotText` TEXT NOT NULL,
                        `isSeen` INTEGER NOT NULL DEFAULT 0,
                        `isNotified` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`userId`, `badgeId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): HankyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HankyDatabase::class.java,
                    "hanky_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
