package com.example.wellness_phone.monitor

import com.example.wellness_phone.data.HourlyUsageEntity
import com.example.wellness_phone.detection.ForegroundInterval
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

private const val MILLIS_PER_MINUTE = 60_000.0

data class HourlyMinutes(val date: LocalDate, val hour: Int, val packageName: String, val minutes: Double)

/** Splits at local hour boundaries; on the October DST change both 03:xx hours land in the same bucket. */
fun splitIntoHourlyMinutes(intervals: List<ForegroundInterval>, zone: ZoneId): List<HourlyMinutes> =
    intervals.flatMap { hourPieces(it, zone) }
        .groupBy { Triple(it.date, it.hour, it.packageName) }
        .map { (key, pieces) -> HourlyMinutes(key.first, key.second, key.third, pieces.sumOf { it.minutes }) }

private fun hourPieces(interval: ForegroundInterval, zone: ZoneId): List<HourlyMinutes> {
    val pieces = mutableListOf<HourlyMinutes>()
    var cursor = interval.start.atZone(zone)
    while (cursor.toInstant() < interval.end) {
        val pieceEnd = minOf(startOfNextHour(cursor), interval.end)
        pieces += HourlyMinutes(cursor.toLocalDate(), cursor.hour, interval.packageName, minutesBetween(cursor.toInstant(), pieceEnd))
        cursor = pieceEnd.atZone(zone)
    }
    return pieces
}

// plusHours works on the instant timeline, so it steps over the skipped March hour correctly.
private fun startOfNextHour(time: ZonedDateTime): Instant = time.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant()

private fun minutesBetween(from: Instant, to: Instant): Double = Duration.between(from, to).toMillis() / MILLIS_PER_MINUTE

fun HourlyMinutes.toEntity(): HourlyUsageEntity = HourlyUsageEntity(date.toString(), hour, packageName, minutes)
