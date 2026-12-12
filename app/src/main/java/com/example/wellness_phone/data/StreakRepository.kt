package com.example.wellness_phone.data

import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate

// Check-in scales agreed in #18 and the backend contract (docs/api.md).
val CHECK_IN_SCALE = 1..5
val NIGHTS_SLEEP_DELAYED_RANGE = 0..7

class StreakRepository(private val dao: StreakDao, private val clock: Clock) {

    fun observeWeeks(): Flow<List<StreakWeekEntity>> = dao.observeWeeks()

    suspend fun saveWeek(weekStart: LocalDate, activeDays: Int, status: StreakWeekStatus) {
        requireMonday(weekStart)
        require(activeDays in 0..7) { "activeDays must be 0..7, was $activeDays" }
        dao.upsertWeek(StreakWeekEntity(weekStart.toString(), activeDays, status))
    }

    fun observeCheckIns(): Flow<List<WeeklyCheckInEntity>> = dao.observeCheckIns()

    suspend fun checkIn(weekStart: LocalDate): WeeklyCheckInEntity? = dao.checkIn(weekStart.toString())

    // The plan of the most recent check-in that has one, for the pause screen.
    suspend fun latestIfThenPlan(): String? = dao.latestIfThenPlan()

    // Saving again for the same week replaces the earlier answers.
    suspend fun saveCheckIn(
        weekStart: LocalDate,
        feltControl: Int,
        focus: Int,
        nightsSleepDelayed: Int,
        weekMood: Int,
        offlineSatisfaction: Int,
        ifThenPlan: String?,
    ) {
        requireMonday(weekStart)
        requireInRange("feltControl", feltControl, CHECK_IN_SCALE)
        requireInRange("focus", focus, CHECK_IN_SCALE)
        requireInRange("nightsSleepDelayed", nightsSleepDelayed, NIGHTS_SLEEP_DELAYED_RANGE)
        requireInRange("weekMood", weekMood, CHECK_IN_SCALE)
        requireInRange("offlineSatisfaction", offlineSatisfaction, CHECK_IN_SCALE)
        dao.upsertCheckIn(
            WeeklyCheckInEntity(
                weekStart = weekStart.toString(),
                feltControl = feltControl,
                focus = focus,
                nightsSleepDelayed = nightsSleepDelayed,
                weekMood = weekMood,
                offlineSatisfaction = offlineSatisfaction,
                ifThenPlan = ifThenPlan,
                answeredAtMillis = clock.millis(),
            ),
        )
    }

    private fun requireMonday(weekStart: LocalDate) =
        require(weekStart.dayOfWeek == DayOfWeek.MONDAY) { "weekStart must be a Monday, was $weekStart" }

    private fun requireInRange(name: String, value: Int, range: IntRange) =
        require(value in range) { "$name must be in $range, was $value" }
}
