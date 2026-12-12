package com.example.wellness_phone.streak

import java.time.DayOfWeek

object StreakThresholds {
    // Two days of slack a week (issue #1, Streak decision).
    const val ACTIVE_DAYS_FOR_WEEK = 5

    // A short week is repaired by this many active days in the week after it.
    const val ACTIVE_DAYS_TO_REPAIR = 6

    val WEEK_START: DayOfWeek = DayOfWeek.MONDAY
}
