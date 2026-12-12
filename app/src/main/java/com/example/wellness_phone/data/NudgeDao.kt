package com.example.wellness_phone.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface NudgeDao {
    @Insert
    suspend fun insert(nudge: NudgeLogEntity): Long

    @Query("SELECT * FROM nudge_log WHERE at_millis >= :fromMillis ORDER BY at_millis")
    suspend fun nudgesSince(fromMillis: Long): List<NudgeLogEntity>

    @Query("UPDATE nudge_log SET choice = :choice WHERE id = :id")
    suspend fun setChoice(id: Long, choice: String)

    @Query("DELETE FROM nudge_log WHERE at_millis < :cutoffMillis")
    suspend fun deleteBefore(cutoffMillis: Long): Int

    @Query("DELETE FROM nudge_log WHERE at_millis > :afterMillis")
    suspend fun deleteAfter(afterMillis: Long)
}
