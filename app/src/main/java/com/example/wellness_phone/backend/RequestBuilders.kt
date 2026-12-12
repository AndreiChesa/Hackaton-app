package com.example.wellness_phone.backend

import com.example.wellness_phone.backend.ContractLimits.DAYS_IN_WEEK
import com.example.wellness_phone.backend.ContractLimits.HOURS_IN_DAY
import com.example.wellness_phone.data.HourlyUsageEntity
import com.example.wellness_phone.data.InterestEntity
import com.example.wellness_phone.data.WeeklyCheckInEntity
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.usageDayStart
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

// Everything here is pure: the caller loads the rows. Only aggregates go out (issue #1).

fun suggestionsRequest(interests: List<InterestEntity>, availableMinutes: Int): SuggestionsRequest? {
    val names = interests.filter { it.enabled }
        .map { it.name.trim().take(ContractLimits.INTEREST_MAX) }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(ContractLimits.MAX_INTERESTS)
    if (names.isEmpty()) return null
    val minutes = availableMinutes.coerceIn(ContractLimits.MIN_AVAILABLE_MINUTES, ContractLimits.MAX_AVAILABLE_MINUTES)
    return SuggestionsRequest(names, minutes)
}

// The one place that knows the Room check-in columns; #45's rename to the contract keys changes only this.
fun checkInFrom(entity: WeeklyCheckInEntity): CheckIn = CheckIn(
    feltControl = entity.feltControl,
    focus = entity.focus,
    nightsSleepDelayed = entity.nightsSleepDelayed,
    weekMood = entity.weekMood,
    offlineSatisfaction = entity.offlineSatisfaction,
)

// Monday of the usage week that contains now; a usage day runs 04:00 to 03:59.
fun weekStartOf(now: Instant, zone: ZoneId): LocalDate =
    usageDayStart(now, zone).atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun usageDateOf(row: HourlyUsageEntity): LocalDate {
    val date = LocalDate.parse(row.date)
    return if (row.hour < DetectionThresholds.USAGE_DAY_START_HOUR) date.minusDays(1) else date
}

private fun dayIndex(row: HourlyUsageEntity, weekStart: LocalDate): Int =
    ChronoUnit.DAYS.between(weekStart, usageDateOf(row)).toInt()

// Rule for days_counted: monitored days run from the first usage day of this week that has any hourly_usage
// row (any app, tagged or not) through today, both included; just today when the week has no rows yet.
fun countedDays(rows: List<HourlyUsageEntity>, weekStart: LocalDate, today: LocalDate): IntRange {
    val todayIndex = ChronoUnit.DAYS.between(weekStart, today).toInt()
    val firstIndex = rows.map { dayIndex(it, weekStart) }
        .filter { it in 0..todayIndex }
        .minOrNull() ?: todayIndex
    return firstIndex..todayIndex
}

// 7 x 24, Monday first. Cells of days outside countedDays stay 0; each cell is capped at 60
// (the repeated hour when daylight saving time ends can add up to more).
fun taggedMinutesByHour(
    rows: List<HourlyUsageEntity>,
    taggedPackages: Set<String>,
    weekStart: LocalDate,
    countedDays: IntRange,
): List<List<Int>> {
    val minutes = Array(DAYS_IN_WEEK) { DoubleArray(HOURS_IN_DAY) }
    for (row in rows) {
        val day = dayIndex(row, weekStart)
        if (row.packageName !in taggedPackages || day !in countedDays) continue
        minutes[day][row.hour] += row.minutes
    }
    return minutes.map { day -> day.map { it.roundToInt().coerceIn(0, ContractLimits.MAX_CELL_MINUTES) } }
}

// Rule for baseline_minutes_per_day: the average tagged minutes per monitored day of the week before
// this one (a day counts when it has any hourly_usage row); 0 when there is no such day yet.
fun baselineMinutesPerDay(rows: List<HourlyUsageEntity>, taggedPackages: Set<String>, weekStart: LocalDate): Int {
    val previousWeekRows = rows.filter { dayIndex(it, weekStart) in -DAYS_IN_WEEK..-1 }
    val monitoredDays = previousWeekRows.map(::usageDateOf).distinct().size
    if (monitoredDays == 0) return 0
    val taggedMinutes = previousWeekRows.filter { it.packageName in taggedPackages }.sumOf { it.minutes }
    return (taggedMinutes / monitoredDays).roundToInt().coerceIn(0, ContractLimits.MAX_DAY_MINUTES)
}

fun taskTitlesForReview(titles: List<String>): List<String> = titles
    .map { it.trim().take(ContractLimits.TASK_TITLE_MAX) }
    .filter { it.isNotEmpty() }
    .take(ContractLimits.MAX_TASK_TITLES)

fun lastPlanForReview(plan: String?): String? =
    plan?.trim()?.take(ContractLimits.LAST_PLAN_MAX)?.ifEmpty { null }

fun budgetForReview(enabled: Boolean, dailyBudgetMinutes: Int?): Int? =
    dailyBudgetMinutes?.takeIf { enabled }?.coerceIn(0, ContractLimits.MAX_DAY_MINUTES)
