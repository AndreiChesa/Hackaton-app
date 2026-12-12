package com.example.wellness_phone.streak

import com.example.wellness_phone.data.StreakWeekStatus
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.streak.StreakThresholds.ACTIVE_DAYS_FOR_WEEK
import com.example.wellness_phone.streak.StreakThresholds.ACTIVE_DAYS_TO_REPAIR
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class StreakWeek(val start: LocalDate, val activeDays: Int, val status: StreakWeekStatus)

data class StreakSummary(
    val currentWeeks: Int,
    val bestWeeks: Int,
    val totalActiveDays: Int,
    val thisWeekActiveDays: Int,
    val thisWeekTarget: Int,
    val isFreshStart: Boolean,
    val finishedWeeks: List<StreakWeek>,
)

/** A day is active with one completed task; a week counts with 5 active days (issue #16, decisions in its comments). */
fun weeklyStreak(completions: List<Instant>, now: Instant, zone: ZoneId): StreakSummary {
    val today = usageDate(now, zone)
    // Completions after now only exist after demo mode moved the clock forward and back.
    val activeDates = completions.filter { it <= now }.map { usageDate(it, zone) }.toSet()
    val thisWeek = weekStart(today)
    val firstWeek = activeDates.minOrNull()?.let(::weekStart) ?: thisWeek

    val counter = StreakCounter()
    var week = firstWeek
    while (week < thisWeek) {
        counter.finishWeek(week, activeDaysIn(week, activeDates), isFirstWeek = week == firstWeek)
        week = week.plusWeeks(1)
    }
    val thisWeekActiveDays = activeDaysIn(thisWeek, activeDates)
    val reachableDays = thisWeekActiveDays + daysStillOpen(today, thisWeek, today in activeDates)
    return counter.summary(thisWeekActiveDays, reachableDays, activeDates.size)
}

private fun usageDate(instant: Instant, zone: ZoneId): LocalDate = usageDayStart(instant, zone).atZone(zone).toLocalDate()

private fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(StreakThresholds.WEEK_START))

private fun activeDaysIn(weekStart: LocalDate, activeDates: Set<LocalDate>): Int =
    activeDates.count { it >= weekStart && it < weekStart.plusWeeks(1) }

// Days of this week that can still become active: the rest of the week, today included unless it already is.
private fun daysStillOpen(today: LocalDate, thisWeek: LocalDate, todayIsActive: Boolean): Int {
    val daysLeftWithToday = ChronoUnit.DAYS.between(today, thisWeek.plusWeeks(1)).toInt()
    return if (todayIsActive) daysLeftWithToday - 1 else daysLeftWithToday
}

private class StreakCounter {
    private val finishedWeeks = mutableListOf<StreakWeek>()
    private var streak = 0
    private var best = 0

    // The streak a short week interrupted; it stays shown while the next week can still repair it.
    private var streakToRepair: Int? = null

    fun finishWeek(start: LocalDate, activeDays: Int, isFirstWeek: Boolean) {
        val repairable = streakToRepair
        streakToRepair = null
        when {
            repairable != null && activeDays >= ACTIVE_DAYS_TO_REPAIR -> {
                markLastWeekRepaired()
                countWeek(start, activeDays, streakAfter = repairable + 2)
            }
            activeDays >= ACTIVE_DAYS_FOR_WEEK -> {
                // After an unrepaired short week, a 5-day week is week 1 of a new series.
                val streakAfter = if (repairable != null) 1 else streak + 1
                countWeek(start, activeDays, streakAfter)
            }
            // The first week can only help: below 5 days it is not a short week.
            isFirstWeek -> Unit
            else -> shortWeek(start, activeDays, repairFailed = repairable != null)
        }
    }

    fun summary(thisWeekActiveDays: Int, reachableDays: Int, totalActiveDays: Int): StreakSummary {
        val repairable = streakToRepair
        if (repairable != null && reachableDays >= ACTIVE_DAYS_TO_REPAIR) {
            return repairWeekSummary(repairable, thisWeekActiveDays, totalActiveDays)
        }
        // A repair that can no longer reach 6 days means this week starts a new series.
        val streakBeforeThisWeek = if (repairable != null) 0 else streak
        val currentWeeks = streakBeforeThisWeek + if (thisWeekActiveDays >= ACTIVE_DAYS_FOR_WEEK) 1 else 0
        return StreakSummary(
            currentWeeks = currentWeeks,
            bestWeeks = maxOf(best, currentWeeks),
            totalActiveDays = totalActiveDays,
            thisWeekActiveDays = thisWeekActiveDays,
            thisWeekTarget = ACTIVE_DAYS_FOR_WEEK,
            isFreshStart = best > 0 && streakBeforeThisWeek == 0,
            finishedWeeks = finishedWeeks.toList(),
        )
    }

    private fun repairWeekSummary(repairable: Int, thisWeekActiveDays: Int, totalActiveDays: Int): StreakSummary {
        val repaired = thisWeekActiveDays >= ACTIVE_DAYS_TO_REPAIR
        val currentWeeks = if (repaired) repairable + 2 else repairable
        val weeks = if (repaired) finishedWeeks.dropLast(1) + finishedWeeks.last().repaired() else finishedWeeks.toList()
        return StreakSummary(
            currentWeeks = currentWeeks,
            bestWeeks = maxOf(best, currentWeeks),
            totalActiveDays = totalActiveDays,
            thisWeekActiveDays = thisWeekActiveDays,
            thisWeekTarget = ACTIVE_DAYS_TO_REPAIR,
            isFreshStart = false,
            finishedWeeks = weeks,
        )
    }

    private fun countWeek(start: LocalDate, activeDays: Int, streakAfter: Int) {
        finishedWeeks += StreakWeek(start, activeDays, StreakWeekStatus.COUNTED)
        streak = streakAfter
        best = maxOf(best, streak)
    }

    private fun shortWeek(start: LocalDate, activeDays: Int, repairFailed: Boolean) {
        finishedWeeks += StreakWeek(start, activeDays, StreakWeekStatus.SHORT)
        if (repairFailed) streak = 0 else if (streak > 0) streakToRepair = streak
    }

    private fun markLastWeekRepaired() {
        finishedWeeks[finishedWeeks.lastIndex] = finishedWeeks.last().repaired()
    }
}

private fun StreakWeek.repaired() = copy(status = StreakWeekStatus.REPAIRED)
