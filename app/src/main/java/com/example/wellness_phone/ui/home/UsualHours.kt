package com.example.wellness_phone.ui.home

import com.example.wellness_phone.detection.RiskyWindow
import java.time.DayOfWeek

enum class UsualDays { WEEKDAYS, WEEKENDS, MOST_DAYS, ONE_DAY, SOME_DAYS }

/** The one learned hour the Tasks tab names, and on which days it comes back. */
data class UsualHours(val startHour: Int, val days: UsualDays, val singleDay: DayOfWeek?)

private val WEEKDAYS = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
private const val MOST_DAYS_MIN = 6

/**
 * Picks the start hour shared by most learned windows (ties go to the larger total peak) and the days it falls on.
 * Null while nothing has been learned yet.
 */
fun usualHours(windows: List<RiskyWindow>): UsualHours? {
    val byHour = windows.groupBy { it.startHour }
    val hour = byHour.maxWithOrNull(compareBy({ it.value.size }, { group -> group.value.sumOf { it.peakMinutes } }))?.key
        ?: return null
    val days = byHour.getValue(hour).map { it.day }.toSet()
    return UsualHours(hour, usualDays(days), days.singleOrNull())
}

private fun usualDays(days: Set<DayOfWeek>): UsualDays = when {
    days == WEEKDAYS -> UsualDays.WEEKDAYS
    days == WEEKEND -> UsualDays.WEEKENDS
    days.size >= MOST_DAYS_MIN -> UsualDays.MOST_DAYS
    days.size == 1 -> UsualDays.ONE_DAY
    else -> UsualDays.SOME_DAYS
}
