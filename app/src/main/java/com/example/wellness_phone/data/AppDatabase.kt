package com.example.wellness_phone.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UsageEventEntity::class,
        HourlyUsageEntity::class,
        NudgeLogEntity::class,
        NotificationLogEntity::class,
        TaggedAppEntity::class,
        SettingsEntity::class,
        InterestEntity::class,
        BudgetChangeEntity::class,
        TaskEntity::class,
        TaskCompletionEntity::class,
        StreakWeekEntity::class,
        WeeklyCheckInEntity::class,
        ApiCacheEntity::class,
    ],
    version = 3,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun nudgeDao(): NudgeDao
    abstract fun notificationLogDao(): NotificationLogDao
    abstract fun settingsDao(): SettingsDao
    abstract fun taskDao(): TaskDao
    abstract fun streakDao(): StreakDao
    abstract fun apiCacheDao(): ApiCacheDao

    companion object {
        private const val DATABASE_NAME = "foreground.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DATABASE_NAME)
                // Replace with real migrations before the first release.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
