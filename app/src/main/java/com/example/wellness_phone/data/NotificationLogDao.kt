package com.example.wellness_phone.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface NotificationLogDao {
    @Insert
    suspend fun insert(entry: NotificationLogEntity)

    @Query("SELECT COUNT(*) FROM notification_log WHERE kind != :silencedKind AND at_millis >= :fromMillis")
    suspend fun countShownSince(fromMillis: Long, silencedKind: String): Int

    @Query("SELECT COUNT(*) FROM notification_log WHERE kind = :kind AND at_millis >= :fromMillis")
    suspend fun countOfKindSince(kind: String, fromMillis: Long): Int

    @Query("SELECT window_start_millis FROM notification_log WHERE kind = :kind AND window_start_millis IS NOT NULL AND window_start_millis >= :fromMillis")
    suspend fun windowStartsOfKind(kind: String, fromMillis: Long): List<Long>

    @Query("DELETE FROM notification_log WHERE at_millis > :afterMillis")
    suspend fun deleteAfter(afterMillis: Long)
}
