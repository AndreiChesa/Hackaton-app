package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class StreakWeekStatus { COUNTED, REPAIRED, SHORT }

// weekStart is the Monday of the week as ISO text. activeDays is 0..7. The streak rules themselves live in #16.
@Entity(tableName = "streak_weeks")
data class StreakWeekEntity(
    @PrimaryKey @ColumnInfo(name = "week_start") val weekStart: String,
    @ColumnInfo(name = "active_days") val activeDays: Int,
    val status: StreakWeekStatus,
)
