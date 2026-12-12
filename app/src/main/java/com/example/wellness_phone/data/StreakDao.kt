package com.example.wellness_phone.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StreakDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeek(week: StreakWeekEntity)

    @Query("SELECT * FROM streak_weeks ORDER BY week_start")
    fun observeWeeks(): Flow<List<StreakWeekEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(checkIn: WeeklyCheckInEntity)

    @Query("SELECT * FROM weekly_checkins WHERE week_start = :weekStart")
    suspend fun checkIn(weekStart: String): WeeklyCheckInEntity?

    @Query("SELECT * FROM weekly_checkins ORDER BY week_start")
    fun observeCheckIns(): Flow<List<WeeklyCheckInEntity>>

    @Query(
        "SELECT if_then_plan FROM weekly_checkins WHERE TRIM(COALESCE(if_then_plan, '')) != '' " +
            "ORDER BY week_start DESC LIMIT 1",
    )
    suspend fun latestIfThenPlan(): String?

    @Query("DELETE FROM weekly_checkins WHERE week_start = :weekStart")
    suspend fun deleteCheckIn(weekStart: String)

    @Query("DELETE FROM weekly_checkins WHERE answered_at_millis > :afterMillis")
    suspend fun deleteCheckInsAnsweredAfter(afterMillis: Long)
}
