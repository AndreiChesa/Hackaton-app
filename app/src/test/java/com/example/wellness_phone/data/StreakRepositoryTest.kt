package com.example.wellness_phone.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class StreakRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: StreakRepository

    private val monday = LocalDate.of(2026, 12, 7)

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        repository = StreakRepository(database.streakDao(), TEST_CLOCK)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun savingAWeekAgainReplacesIt() = runBlocking {
        repository.saveWeek(monday, activeDays = 3, status = StreakWeekStatus.SHORT)
        repository.saveWeek(monday, activeDays = 5, status = StreakWeekStatus.COUNTED)

        assertEquals(listOf(StreakWeekEntity("2026-12-07", 5, StreakWeekStatus.COUNTED)), repository.observeWeeks().first())
    }

    @Test
    fun weeksAreOrderedByStart() = runBlocking {
        repository.saveWeek(monday, activeDays = 6, status = StreakWeekStatus.REPAIRED)
        repository.saveWeek(monday.minusWeeks(1), activeDays = 4, status = StreakWeekStatus.SHORT)

        assertEquals(listOf("2026-11-30", "2026-12-07"), repository.observeWeeks().first().map { it.weekStart })
    }

    @Test(expected = IllegalArgumentException::class)
    fun weekMustStartOnMonday() = runBlocking {
        repository.saveWeek(monday.plusDays(1), activeDays = 5, status = StreakWeekStatus.COUNTED)
    }

    @Test
    fun checkInStoresAnswersPlanAndClockTime() = runBlocking {
        repository.saveCheckIn(monday, listOf(1, 2, 3, 4, 5), ifThenPlan = "Dacă e 22:00, atunci citesc.")

        val checkIn = repository.checkIn(monday)

        assertEquals(
            WeeklyCheckInEntity("2026-12-07", 1, 2, 3, 4, 5, "Dacă e 22:00, atunci citesc.", TEST_NOW.toEpochMilli()),
            checkIn,
        )
        assertEquals(listOf(checkIn), repository.observeCheckIns().first())
    }

    @Test
    fun missingCheckInIsNull() = runBlocking {
        assertNull(repository.checkIn(monday))
    }

    @Test(expected = IllegalArgumentException::class)
    fun checkInNeedsFiveAnswers() = runBlocking {
        repository.saveCheckIn(monday, listOf(1, 2, 3, 4), ifThenPlan = null)
    }

    @Test(expected = IllegalArgumentException::class)
    fun checkInAnswersAreOneToFive() = runBlocking {
        repository.saveCheckIn(monday, listOf(1, 2, 3, 4, 6), ifThenPlan = null)
    }
}
