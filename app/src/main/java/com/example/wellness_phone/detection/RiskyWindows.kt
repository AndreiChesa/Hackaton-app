package com.example.wellness_phone.detection

import java.time.DayOfWeek
import java.time.Instant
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
