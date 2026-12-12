package com.example.wellness_phone.detection

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.pow

internal const val HOURS_PER_DAY = 24
internal const val DAYS_PER_WEEK = 7
private const val MILLIS_PER_MINUTE = 60_000.0

data class HourBucket(val date: LocalDate, val hour: Int, val minutes: Double)

class RiskGrid(private val cells: Map<Pair<DayOfWeek, Int>, Double> = emptyMap()) {
    fun minutesAt(day: DayOfWeek, hour: Int): Double = cells[day to hour] ?: 0.0

    // False before any minute on a chosen app is recorded, when there is nothing to show yet.
    val hasMinutes: Boolean get() = cells.values.any { it > 0.0 }
}

/** Splits at local hour boundaries; the repeated October hour lands in one bucket. */
fun splitIntoHourBuckets(intervals: List<ForegroundInterval>, zone: ZoneId): List<HourBucket> {
    val minutesByHour = mutableMapOf<Pair<LocalDate, Int>, Double>()
    for (interval in intervals) {
        addHourMinutes(interval, zone, minutesByHour)
    }
    return minutesByHour.map { (hour, minutes) -> HourBucket(hour.first, hour.second, minutes) }
}

private fun addHourMinutes(
    interval: ForegroundInterval,
    zone: ZoneId,
    minutesByHour: MutableMap<Pair<LocalDate, Int>, Double>,
) {
    var cursor = interval.start.atZone(zone)
    while (cursor.toInstant() < interval.end) {
        val hourEnd = minOf(nextFullHour(cursor).toInstant(), interval.end)
        val minutes = ChronoUnit.MILLIS.between(cursor.toInstant(), hourEnd) / MILLIS_PER_MINUTE
        val key = cursor.toLocalDate() to cursor.hour
        minutesByHour[key] = (minutesByHour[key] ?: 0.0) + minutes
        cursor = hourEnd.atZone(zone)
    }
}

private fun nextFullHour(time: ZonedDateTime): ZonedDateTime = time.truncatedTo(ChronoUnit.HOURS).plusHours(1)

/**
 * Weighted average minutes per weekday and hour over the last [DetectionThresholds.GRID_WEEKS] weeks.
 * Each week back halves a day's weight, so recent habits count more. Today is excluded because it is partial.
 */
fun buildRiskGrid(buckets: List<HourBucket>, observedFrom: LocalDate, today: LocalDate): RiskGrid {
    val lastDate = today.minusDays(1)
    val firstDate = maxOf(observedFrom, today.minusDays((DetectionThresholds.GRID_WEEKS * DAYS_PER_WEEK).toLong()))
    val observedDates = generateSequence(firstDate) { it.plusDays(1) }.takeWhile { it <= lastDate }.toList()
    val weights = observedDates.associateWith { decayWeight(it, lastDate) }
    val minutesByDateHour = buckets.groupBy({ it.date to it.hour }, { it.minutes }).mapValues { it.value.sum() }
    val cells = mutableMapOf<Pair<DayOfWeek, Int>, Double>()
    for (day in DayOfWeek.values()) {
        val datesOfDay = observedDates.filter { it.dayOfWeek == day }
        val totalWeight = datesOfDay.sumOf { weights.getValue(it) }
        if (totalWeight == 0.0) continue
        for (hour in 0 until HOURS_PER_DAY) {
            val weighted = datesOfDay.sumOf { weights.getValue(it) * (minutesByDateHour[it to hour] ?: 0.0) }
            cells[day to hour] = weighted / totalWeight
        }
    }
    return RiskGrid(cells)
}

private fun decayWeight(date: LocalDate, lastDate: LocalDate): Double {
    val weeksBack = ChronoUnit.DAYS.between(date, lastDate) / DAYS_PER_WEEK
    return DetectionThresholds.WEEKLY_DECAY.pow(weeksBack.toDouble())
}
