package com.example.wellness_phone.detection

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class RiskyWindow(
    val day: DayOfWeek,
    val startHour: Int,
    val endHourExclusive: Int,
    val peakMinutes: Double,
)

/** The start of this window today if [now] falls inside it, else null. */
fun RiskyWindow.activeSince(now: Instant, zone: ZoneId): Instant? {
    val local = now.atZone(zone)
    if (local.dayOfWeek != day) return null
    if (local.hour !in startHour until endHourExclusive) return null
    return local.toLocalDate().atTime(startHour, 0).atZone(zone).toInstant()
}

fun topRiskyWindows(grid: RiskGrid): List<RiskyWindow> =
    DayOfWeek.values()
        .flatMap { windowsOfDay(grid, it) }
        .sortedWith(compareByDescending<RiskyWindow> { it.peakMinutes }.thenBy { it.day }.thenBy { it.startHour })
        .take(DetectionThresholds.MAX_RISKY_WINDOWS)

// Windows never span midnight, so each weekday is scanned on its own.
private fun windowsOfDay(grid: RiskGrid, day: DayOfWeek): List<RiskyWindow> {
    val windows = mutableListOf<RiskyWindow>()
    var startHour: Int? = null
    var peak = 0.0
    for (hour in 0..HOURS_PER_DAY) {
        val minutes = if (hour < HOURS_PER_DAY) grid.minutesAt(day, hour) else 0.0
        if (minutes >= DetectionThresholds.MIN_RISKY_MINUTES) {
            startHour = startHour ?: hour
            peak = maxOf(peak, minutes)
            continue
        }
        startHour?.let { windows += RiskyWindow(day, it, hour, peak) }
        startHour = null
        peak = 0.0
    }
    return windows
}

/** The first start of this window strictly after [now], this week or next. */
fun RiskyWindow.nextStart(now: Instant, zone: ZoneId): Instant {
    val today = now.atZone(zone).toLocalDate()
    val daysAhead = (day.value - today.dayOfWeek.value + DAYS_PER_WEEK) % DAYS_PER_WEEK
    val thisWeek = startOn(today.plusDays(daysAhead.toLong()), zone)
    if (thisWeek > now) return thisWeek
    return startOn(today.plusDays((daysAhead + DAYS_PER_WEEK).toLong()), zone)
}

private fun RiskyWindow.startOn(date: LocalDate, zone: ZoneId): Instant =
    date.atTime(startHour, 0).atZone(zone).toInstant()
