package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.detection.HOURS_PER_DAY
import com.example.wellness_phone.detection.RiskyWindow
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// Three days in a row or more read as a range ("Mon to Fri"); two stay a list ("Sat and Sun").
private const val MIN_DAYS_FOR_RANGE = 3
private val hourFormat = DateTimeFormatter.ofPattern("HH:mm")

/** "Mon to Fri 21:00–23:00; Sat 22:00–00:00": windows with the same hours share one entry, days in week order. */
fun usualWindowsText(windows: List<RiskyWindow>): String =
    windows.groupBy { it.startHour to it.endHourExclusive }
        .map { (hours, group) -> group.map { it.day }.sorted() to hours }
        .sortedWith(compareBy({ it.first.first() }, { it.second.first }))
        .joinToString("; ") { (days, hours) -> "${daysText(days)} ${hourRangeText(hours.first, hours.second)}" }

fun daysText(days: List<DayOfWeek>): String = joinWithAnd(dayRuns(days.distinct().sorted()).flatMap(::runLabels))

fun hourRangeText(startHour: Int, endHourExclusive: Int): String {
    val from = LocalTime.of(startHour, 0).format(hourFormat)
    val to = LocalTime.of(endHourExclusive % HOURS_PER_DAY, 0).format(hourFormat)
    return "$from–$to"
}

fun dayLabel(day: DayOfWeek): String = day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

private fun dayRuns(sortedDays: List<DayOfWeek>): List<List<DayOfWeek>> {
    val runs = mutableListOf<MutableList<DayOfWeek>>()
    for (day in sortedDays) {
        val run = runs.lastOrNull()
        if (run != null && run.last().value + 1 == day.value) run.add(day) else runs.add(mutableListOf(day))
    }
    return runs
}

private fun runLabels(run: List<DayOfWeek>): List<String> =
    if (run.size >= MIN_DAYS_FOR_RANGE) listOf("${dayLabel(run.first())} to ${dayLabel(run.last())}") else run.map(::dayLabel)

fun joinWithAnd(parts: List<String>): String =
    if (parts.size <= 1) parts.joinToString() else parts.dropLast(1).joinToString() + " and " + parts.last()
