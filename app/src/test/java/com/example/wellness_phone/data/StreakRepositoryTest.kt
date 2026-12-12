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
    fun checkInStoresNamedAnswersPlanAndClockTime() = runBlocking {
        saveCheckIn(feltControl = 1, focus = 2, nightsSleepDelayed = 3, weekMood = 4, offlineSatisfaction = 5, plan = PLAN)

        val checkIn = repository.checkIn(monday)

        val expected = WeeklyCheckInEntity(
            weekStart = "2026-12-07",
            feltControl = 1,
            focus = 2,
            nightsSleepDelayed = 3,
            weekMood = 4,
            offlineSatisfaction = 5,
            ifThenPlan = PLAN,
            answeredAtMillis = TEST_NOW.toEpochMilli(),
        )
        assertEquals(expected, checkIn)
        assertEquals(listOf(checkIn), repository.observeCheckIns().first())
    }

    @Test
    fun missingCheckInIsNull() = runBlocking {
        assertNull(repository.checkIn(monday))
    }

    @Test
    fun checkInAcceptsZeroAndSevenNights() = runBlocking {
        saveCheckIn(nightsSleepDelayed = 0)
        assertEquals(0, repository.checkIn(monday)?.nightsSleepDelayed)

        saveCheckIn(nightsSleepDelayed = 7)
        assertEquals(7, repository.checkIn(monday)?.nightsSleepDelayed)
    }

    @Test(expected = IllegalArgumentException::class)
    fun checkInRejectsEightNights() = runBlocking {
        saveCheckIn(nightsSleepDelayed = 8)
    }

    @Test(expected = IllegalArgumentException::class)
    fun checkInRejectsNegativeNights() = runBlocking {
        saveCheckIn(nightsSleepDelayed = -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun checkInRejectsZeroOnAOneToFiveScale() = runBlocking {
        saveCheckIn(feltControl = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun checkInRejectsSixOnAOneToFiveScale() = runBlocking {
        saveCheckIn(offlineSatisfaction = 6)
    }

    @Test(expected = IllegalArgumentException::class)
    fun checkInWeekMustStartOnMonday() = runBlocking {
        repository.saveCheckIn(monday.plusDays(1), 3, 3, 2, 3, 3, ifThenPlan = null)
    }

    @Test
    fun latestIfThenPlanIsFromTheNewestWeekThatHasOne() = runBlocking {
        repository.saveCheckIn(monday.minusWeeks(2), 3, 3, 2, 3, 3, ifThenPlan = "Older plan")
        repository.saveCheckIn(monday.minusWeeks(1), 3, 3, 2, 3, 3, ifThenPlan = PLAN)
        repository.saveCheckIn(monday, 3, 3, 2, 3, 3, ifThenPlan = null)
        repository.saveCheckIn(monday.plusWeeks(1), 3, 3, 2, 3, 3, ifThenPlan = "   ")

        assertEquals(PLAN, repository.latestIfThenPlan())
    }

    @Test
    fun latestIfThenPlanIsNullWithoutAnyPlan() = runBlocking {
        assertNull(repository.latestIfThenPlan())

        saveCheckIn(plan = null)

        assertNull(repository.latestIfThenPlan())
    }

    private suspend fun saveCheckIn(
        feltControl: Int = 3,
        focus: Int = 3,
        nightsSleepDelayed: Int = 2,
        weekMood: Int = 3,
        offlineSatisfaction: Int = 3,
        plan: String? = null,
    ) = repository.saveCheckIn(monday, feltControl, focus, nightsSleepDelayed, weekMood, offlineSatisfaction, plan)

    private companion object {
        const val PLAN = "Dacă e 22:00, atunci citesc."
    }
}
