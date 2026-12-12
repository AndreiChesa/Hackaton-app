package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// weekStart is the Monday of the week as ISO text. Column names are the check-in keys of the backend
// contract (docs/api.md); the scales are in StreakRepository.
@Entity(tableName = "weekly_checkins")
data class WeeklyCheckInEntity(
    @PrimaryKey @ColumnInfo(name = "week_start") val weekStart: String,
    @ColumnInfo(name = "felt_control") val feltControl: Int,
    val focus: Int,
    @ColumnInfo(name = "nights_sleep_delayed") val nightsSleepDelayed: Int,
    @ColumnInfo(name = "week_mood") val weekMood: Int,
    @ColumnInfo(name = "offline_satisfaction") val offlineSatisfaction: Int,
    @ColumnInfo(name = "if_then_plan") val ifThenPlan: String?,
    @ColumnInfo(name = "answered_at_millis") val answeredAtMillis: Long,
)
