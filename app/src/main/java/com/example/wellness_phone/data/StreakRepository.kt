package com.example.wellness_phone.data

import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate

private const val CHECK_IN_ANSWER_COUNT = 5
private val CHECK_IN_ANSWER_RANGE = 1..5

class StreakRepository(private val dao: StreakDao, private val clock: Clock) {

    fun observeWeeks(): Flow<List<StreakWeekEntity>> = dao.observeWeeks()

    suspend fun saveWeek(weekStart: LocalDate, activeDays: Int, status: StreakWeekStatus) {
        requireMonday(weekStart)
        require(activeDays in 0..7) { "activeDays must be 0..7, was $activeDays" }
        dao.upsertWeek(StreakWeekEntity(weekStart.toString(), activeDays, status))
    }

    fun observeCheckIns(): Flow<List<WeeklyCheckInEntity>> = dao.observeCheckIns()

    suspend fun checkIn(weekStart: LocalDate): WeeklyCheckInEntity? = dao.checkIn(weekStart.toString())

    // Saving again for the same week replaces the earlier answers.
    suspend fun saveCheckIn(weekStart: LocalDate, answers: List<Int>, ifThenPlan: String?) {
        requireMonday(weekStart)
        require(answers.size == CHECK_IN_ANSWER_COUNT) { "Expected $CHECK_IN_ANSWER_COUNT answers, got ${answers.size}" }
        require(answers.all { it in CHECK_IN_ANSWER_RANGE }) { "Answers must be 1..5, were $answers" }
        dao.upsertCheckIn(
            WeeklyCheckInEntity(
                weekStart = weekStart.toString(),
                answer1 = answers[0],
                answer2 = answers[1],
                answer3 = answers[2],
                answer4 = answers[3],
                answer5 = answers[4],
                ifThenPlan = ifThenPlan,
                answeredAtMillis = clock.millis(),
            ),
        )
    }

    private fun requireMonday(weekStart: LocalDate) =
        require(weekStart.dayOfWeek == DayOfWeek.MONDAY) { "weekStart must be a Monday, was $weekStart" }
}
