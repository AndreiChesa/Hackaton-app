package com.example.wellness_phone.spike

import androidx.room.withTransaction
import com.example.wellness_phone.data.AppDatabase
import java.time.Instant

/**
 * Rows written while the demo clock was ahead carry future times: a check-in's plan would stay on every pause
 * screen and a heads-up would count against today. Everything dated after real now is from demo mode, so it goes.
 */
suspend fun removeRowsDatedAfter(database: AppDatabase, realNow: Instant) {
    val afterMillis = realNow.toEpochMilli()
    database.withTransaction {
        database.streakDao().deleteCheckInsAnsweredAfter(afterMillis)
        database.taskDao().deleteCompletionsAfter(afterMillis)
        database.nudgeDao().deleteAfter(afterMillis)
        database.notificationLogDao().deleteAfter(afterMillis)
    }
}
