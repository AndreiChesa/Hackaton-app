package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// weekStart is the Monday of the week as ISO text. Each answer is 1..5; the question wording lives in #18.
@Entity(tableName = "weekly_checkins")
data class WeeklyCheckInEntity(
    @PrimaryKey @ColumnInfo(name = "week_start") val weekStart: String,
    @ColumnInfo(name = "answer_1") val answer1: Int,
    @ColumnInfo(name = "answer_2") val answer2: Int,
    @ColumnInfo(name = "answer_3") val answer3: Int,
    @ColumnInfo(name = "answer_4") val answer4: Int,
    @ColumnInfo(name = "answer_5") val answer5: Int,
    @ColumnInfo(name = "if_then_plan") val ifThenPlan: String?,
    @ColumnInfo(name = "answered_at_millis") val answeredAtMillis: Long,
)
