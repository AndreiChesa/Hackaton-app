package com.example.wellness_phone.detection

import com.example.wellness_phone.detection.DetectionThresholds.BEDTIME_CHOICE_STEP
import com.example.wellness_phone.detection.DetectionThresholds.DAILY_BUDGET_STEP_MINUTES
import com.example.wellness_phone.detection.DetectionThresholds.MAX_DAILY_BUDGET_MINUTES
import com.example.wellness_phone.detection.DetectionThresholds.MIN_DAILY_BUDGET_MINUTES
import com.example.wellness_phone.detection.DetectionThresholds.USAGE_DAY_START_HOUR
import com.example.wellness_phone.detection.DetectionThresholds.WIND_DOWN_LEAD
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// Shown to the user and saved as the settings' wind-down time.
val CLOCK_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun windDownFor(bedtime: LocalTime): LocalTime = bedtime.minus(WIND_DOWN_LEAD)

/** Every bedtime of the day, in the order their wind-downs fall in the usage day: from 05:00 (wind-down at 04:00) round to 04:45. */
fun bedtimeChoices(): List<LocalTime> {
    val first = LocalTime.of(USAGE_DAY_START_HOUR, 0).plus(WIND_DOWN_LEAD)
    val count = Duration.ofDays(1).dividedBy(BEDTIME_CHOICE_STEP).toInt()
    return generateSequence(first) { it.plus(BEDTIME_CHOICE_STEP) }.take(count).toList()
}

// A long list opens with the chosen bedtime (or the suggested one) a couple of rows down, fully in view.
private const val BEDTIME_ROWS_SHOWN_ABOVE = 2

/** The bedtime row a picker scrolls to first, so the chosen or suggested time is in view with its neighbours above. */
fun bedtimeListStart(chosen: LocalTime?): Int {
    val index = bedtimeChoices().indexOf(chosen ?: DetectionThresholds.DEFAULT_BEDTIME)
    return (index - BEDTIME_ROWS_SHOWN_ABOVE).coerceAtLeast(0)
}

fun budgetChoices(): List<Int> =
    (MIN_DAILY_BUDGET_MINUTES..MAX_DAILY_BUDGET_MINUTES step DAILY_BUDGET_STEP_MINUTES).toList()
