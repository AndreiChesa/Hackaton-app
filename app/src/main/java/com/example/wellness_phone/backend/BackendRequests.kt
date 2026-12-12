package com.example.wellness_phone.backend

import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.StreakRepository
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.nudge.NudgeSettingsSource
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

// Loads the week's aggregates from Room and hands them to the pure builders.
class BackendRequests(
    private val usage: UsageRepository,
    private val settings: SettingsRepository,
    private val tasks: TasksRepository,
    private val streak: StreakRepository,
    private val nudgeSettings: NudgeSettingsSource,
    private val clock: Clock,
) {

    // Null when no interest is enabled: the contract needs at least one.
    suspend fun suggestions(availableMinutes: Int): SuggestionsRequest? =
        suggestionsRequest(settings.observeInterests().first(), availableMinutes)

    // Null until this week's check-in is answered.
    suspend fun weeklyReview(): WeeklyReviewRequest? {
        val zone = clock.zone
        val weekStart = weekStartOf(clock.instant(), zone)
        val checkIn = streak.checkIn(weekStart) ?: return null
        val tagged = nudgeSettings.current().taggedApps
        // From last week (baseline) through next Monday, whose 00:00-03:59 belong to this Sunday.
        val rows = usage.hourlyUsageBetween(weekStart.minusWeeks(1), weekStart.plusWeeks(1))
        val days = countedDays(rows, weekStart, today(zone))
        val stored = settings.settings()
        return WeeklyReviewRequest(
            checkIn = checkInFrom(checkIn),
            tasksDone = tasksDoneSince(weekStart, zone),
            taggedMinutesByHour = taggedMinutesByHour(rows, tagged, weekStart, days),
            baselineMinutesPerDay = baselineMinutesPerDay(rows, tagged, weekStart),
            daysCounted = days.count(),
            budgetMinutes = budgetForReview(stored.budgetEnabled, stored.dailyBudgetMinutes),
            lastPlan = lastPlanForReview(streak.checkIn(weekStart.minusWeeks(1))?.ifThenPlan),
            taskTitles = taskTitlesForReview(tasks.observeActiveTasks().first().map { it.title }),
        )
    }

    private fun today(zone: ZoneId): LocalDate = usageDayStart(clock.instant(), zone).atZone(zone).toLocalDate()

    private suspend fun tasksDoneSince(weekStart: LocalDate, zone: ZoneId): Int {
        val from = weekStart.atTime(DetectionThresholds.USAGE_DAY_START_HOUR, 0).atZone(zone).toInstant()
        return tasks.observeCompletionsSince(from).first().size.coerceAtMost(ContractLimits.MAX_TASKS_DONE)
    }
}
