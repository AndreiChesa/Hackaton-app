package com.example.wellness_phone.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UsageEventEntity::class,
        HourlyUsageEntity::class,
        InterestEntity::class,
        OnboardingStateEntity::class,
        TaskCompletionEntity::class,
    ],
    version = 2,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun interestDao(): InterestDao
    abstract fun taskCompletionDao(): TaskCompletionDao

    companion object {
        private const val DATABASE_NAME = "foreground.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DATABASE_NAME)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
