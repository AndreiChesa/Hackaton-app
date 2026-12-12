package com.example.wellness_phone.detection

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

private val usageDayStartTime: LocalTime = LocalTime.of(DetectionThresholds.USAGE_DAY_START_HOUR, 0)

fun usageDayStart(now: Instant, zone: ZoneId): Instant {
    val local = now.atZone(zone)
    val date = if (local.toLocalTime() < usageDayStartTime) local.toLocalDate().minusDays(1) else local.toLocalDate()
    return date.atTime(usageDayStartTime).atZone(zone).toInstant()
}

fun isAfterWindDown(now: Instant, windDown: LocalTime, zone: ZoneId): Boolean =
    windDownSince(now, windDown, zone) != null

/** The wind-down instant of the current usage day if it has passed, else null. */
fun windDownSince(now: Instant, windDown: LocalTime, zone: ZoneId): Instant? {
    if (isMorning(windDown)) return null
    val dayStartDate = usageDayStart(now, zone).atZone(zone).toLocalDate()
    // A wind-down such as 00:30 falls on the calendar day after the usage day began.
    val windDownDate = if (windDown < usageDayStartTime) dayStartDate.plusDays(1) else dayStartDate
    val windDownStart = windDownDate.atTime(windDown).atZone(zone).toInstant()
    return if (now >= windDownStart) windDownStart else null
}

private fun isMorning(time: LocalTime): Boolean =
    time >= usageDayStartTime && time.hour < DetectionThresholds.EARLIEST_WIND_DOWN_HOUR
