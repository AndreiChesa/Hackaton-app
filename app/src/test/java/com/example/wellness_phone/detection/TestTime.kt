package com.example.wellness_phone.detection

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

val ZONE: ZoneId = ZoneId.of("Europe/Bucharest")

const val APP_A = "com.example.tagged.a"
const val APP_B = "com.example.tagged.b"
const val UNTAGGED = "com.example.untagged"

// December 2026 has no DST change; the 14th is a Monday.
fun at(time: String, day: Int = 14): Instant =
    LocalDate.of(2026, 12, day).atTime(LocalTime.parse(time)).atZone(ZONE).toInstant()

fun event(type: UsageEventType, time: String, packageName: String? = null, day: Int = 14) =
    UsageEvent(at(time, day), type, packageName)

fun interval(packageName: String, from: String, to: String, day: Int = 14, toDay: Int = day) =
    ForegroundInterval(packageName, at(from, day), at(to, toDay))
