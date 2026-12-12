package com.example.wellness_phone.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UsageEventEntity::class, HourlyUsageEntity::class, NudgeLogEntity::class, NotificationLogEntity::class],
    version = 2,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun nudgeDao(): NudgeDao
    abstract fun notificationLogDao(): NotificationLogDao

    companion object {
        private const val DATABASE_NAME = "foreground.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DATABASE_NAME)
                // Replace with real migrations before the first release.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
