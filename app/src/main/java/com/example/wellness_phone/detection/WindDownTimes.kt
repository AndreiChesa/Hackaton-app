package com.example.wellness_phone.detection

import com.example.wellness_phone.detection.DetectionThresholds.BEDTIME_CHOICE_STEP
import com.example.wellness_phone.detection.DetectionThresholds.DAILY_BUDGET_STEP_MINUTES
import com.example.wellness_phone.detection.DetectionThresholds.EARLIEST_BEDTIME_HOUR
import com.example.wellness_phone.detection.DetectionThresholds.EARLIEST_WIND_DOWN_HOUR
import com.example.wellness_phone.detection.DetectionThresholds.MAX_DAILY_BUDGET_MINUTES
import com.example.wellness_phone.detection.DetectionThresholds.MIN_DAILY_BUDGET_MINUTES
import com.example.wellness_phone.detection.DetectionThresholds.USAGE_DAY_START_HOUR
import com.example.wellness_phone.detection.DetectionThresholds.WIND_DOWN_LEAD
import java.time.LocalTime

// The window runs past midnight, so a time is inside it when it is late in the day or early in the morning.
private fun isBetweenHourAndDayStart(time: LocalTime, earliestHour: Int): Boolean =
    time.hour >= earliestHour || time.hour < USAGE_DAY_START_HOUR

/** Detection only uses a wind-down from 12:00 to 03:59 (see #7). */
fun isAllowedWindDownTime(time: LocalTime): Boolean = isBetweenHourAndDayStart(time, EARLIEST_WIND_DOWN_HOUR)

fun isAllowedBedtime(time: LocalTime): Boolean = isBetweenHourAndDayStart(time, EARLIEST_BEDTIME_HOUR)

fun windDownFor(bedtime: LocalTime): LocalTime = bedtime.minus(WIND_DOWN_LEAD)

/** Bedtimes from 20:00 to 03:45, crossing midnight once. */
fun bedtimeChoices(): List<LocalTime> =
    generateSequence(LocalTime.of(EARLIEST_BEDTIME_HOUR, 0)) { it.plus(BEDTIME_CHOICE_STEP) }
        .takeWhile(::isAllowedBedtime)
        .toList()

fun budgetChoices(): List<Int> =
    (MIN_DAILY_BUDGET_MINUTES..MAX_DAILY_BUDGET_MINUTES step DAILY_BUDGET_STEP_MINUTES).toList()
