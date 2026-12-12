package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.StreakRepository
import com.example.wellness_phone.data.TEST_CLOCK
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ProfileRouteTest {

    private lateinit var database: AppDatabase
    private lateinit var streak: StreakRepository

    private val monday = LocalDate.of(2026, 12, 7)
    private val answers = mapOf(
        CheckInQuestion.FELT_CONTROL to 2,
        CheckInQuestion.FOCUS to 3,
        CheckInQuestion.NIGHTS_SLEEP_DELAYED to 0,
        CheckInQuestion.WEEK_MOOD to 4,
        CheckInQuestion.OFFLINE_SATISFACTION to 5,
    )

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        streak = StreakRepository(database.streakDao(), TEST_CLOCK)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun noCheckInYetMeansNoAnswers() {
        assertEquals(emptyMap<CheckInQuestion, Int>(), checkInAnswers(null))
    }

    @Test
    fun savedAnswersReadBackUnchanged() = runBlocking {
        saveCheckInAnswers(streak, monday, answers)

        assertEquals(answers, checkInAnswers(streak.checkIn(monday)))
    }

    @Test
    fun savingAgainKeepsTheStoredPlan() = runBlocking {
        streak.saveCheckIn(monday, 1, 1, 1, 1, 1, ifThenPlan = PLAN)

        saveCheckInAnswers(streak, monday, answers)

        assertEquals(PLAN, streak.checkIn(monday)?.ifThenPlan)
        assertEquals(answers, checkInAnswers(streak.checkIn(monday)))
    }

    private companion object {
        const val PLAN = "If I open a video app after 22:00, then I put the phone on the charger."
    }
}
