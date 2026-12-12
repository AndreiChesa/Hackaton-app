package com.example.wellness_phone.ui.review

import com.example.wellness_phone.backend.BackendResult
import com.example.wellness_phone.backend.ContractLimits
import com.example.wellness_phone.backend.WEEKLY_REVIEW_ENDPOINT
import com.example.wellness_phone.backend.WeeklyReviewRequest
import com.example.wellness_phone.backend.WeeklyReviewResponse
import com.example.wellness_phone.backend.sampleBody
import com.example.wellness_phone.backend.sampleWeeklyReviewRequest
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.StreakRepository
import com.example.wellness_phone.data.TEST_CLOCK
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class WeeklyReviewViewModelTest {

    private lateinit var database: AppDatabase
    private lateinit var streak: StreakRepository
    private val job = SupervisorJob()
    private val sampleResponse = WeeklyReviewResponse.parse(sampleBody(WEEKLY_REVIEW_ENDPOINT))!!
    private var reply: BackendResult<WeeklyReviewResponse> = BackendResult.Fresh(sampleResponse)
    private val sentRequests = mutableListOf<WeeklyReviewRequest>()

    // TEST_CLOCK is Saturday 2026-12-12, so the week starts on Monday 2026-12-07.
    private val thisMonday = LocalDate.of(2026, 12, 7)

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        streak = StreakRepository(database.streakDao(), TEST_CLOCK)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun viewModel(clock: Clock = TEST_CLOCK) = WeeklyReviewViewModel(
        streak = streak,
        buildRequest = { sampleWeeklyReviewRequest().copy(tasksDone = 4) },
        fetchReview = { request -> sentRequests += request; reply },
        clock = clock,
        scope = CoroutineScope(job + Dispatchers.Unconfined),
    ).also { settle() }

    private fun settle() = runBlocking { job.children.toList().joinAll() }

    private fun WeeklyReviewViewModel.answerAll() {
        answer(CheckInQuestion.FELT_CONTROL, 4)
        answer(CheckInQuestion.FOCUS, 3)
        answer(CheckInQuestion.NIGHTS_SLEEP_DELAYED, 2)
        answer(CheckInQuestion.WEEK_MOOD, 5)
        answer(CheckInQuestion.OFFLINE_SATISFACTION, 1)
    }

    private suspend fun saveCheckIn(weekStart: LocalDate, plan: String?) =
        streak.saveCheckIn(weekStart, 3, 3, 1, 3, 3, plan)

    @Test
    fun answersAreSavedThenReviewedThenThePlanIsStoredOnThisWeek() = runBlocking {
        val vm = viewModel()
        assertEquals(ReviewStep.CHECK_IN, vm.state.value.step)

        vm.answerAll()
        vm.submitCheckIn()
        settle()

        val saved = streak.checkIn(thisMonday)!!
        assertEquals(listOf(4, 3, 2, 5, 1), listOf(saved.feltControl, saved.focus, saved.nightsSleepDelayed, saved.weekMood, saved.offlineSatisfaction))
        assertEquals(1, sentRequests.size)
        assertEquals(ReviewStep.REVIEW, vm.state.value.step)
        assertEquals(ReviewContent.FromBackend(sampleResponse, cachedOn = null), vm.state.value.review)
        assertEquals(sampleResponse.plans, vm.state.value.suggestedPlans)

        vm.goToPlan()
        vm.savePlan(sampleResponse.plans.first())
        settle()

        assertEquals(ReviewStep.DONE, vm.state.value.step)
        assertEquals(sampleResponse.plans.first(), streak.checkIn(thisMonday)!!.ifThenPlan)
        assertEquals(4, streak.checkIn(thisMonday)!!.feltControl)
    }

    @Test
    fun submitWaitsForAllFiveAnswers() {
        val vm = viewModel()
        vm.answer(CheckInQuestion.FELT_CONTROL, 4)
        vm.answer(CheckInQuestion.NIGHTS_SLEEP_DELAYED, 8)
        vm.submitCheckIn()
        settle()

        assertEquals(ReviewStep.CHECK_IN, vm.state.value.step)
        assertNull(vm.state.value.answers[CheckInQuestion.NIGHTS_SLEEP_DELAYED])
    }

    @Test
    fun anAnsweredWeekOpensOnTheReviewWithLastWeeksPlan() = runBlocking {
        saveCheckIn(thisMonday.minusWeeks(1), plan = "If it is 22:00, then I read.")
        saveCheckIn(thisMonday, plan = null)

        val vm = viewModel()

        assertEquals(ReviewStep.REVIEW, vm.state.value.step)
        assertEquals("If it is 22:00, then I read.", vm.state.value.lastWeekPlan)
        assertTrue(vm.state.value.review is ReviewContent.FromBackend)
    }

    @Test
    fun theShippedSampleIsNotShownAsTheUsersReview() = runBlocking {
        saveCheckIn(thisMonday, plan = null)
        reply = BackendResult.Cached(sampleResponse, fetchedAtMillis = null)

        val vm = viewModel()

        assertEquals(ReviewContent.Local(tasksDone = 4), vm.state.value.review)
        assertEquals(emptyList<String>(), vm.state.value.suggestedPlans)
    }

    @Test
    fun unavailableShowsTheLocalFallback() = runBlocking {
        saveCheckIn(thisMonday, plan = null)
        reply = BackendResult.Unavailable

        val vm = viewModel()

        assertEquals(ReviewContent.Local(tasksDone = 4), vm.state.value.review)
    }

    @Test
    fun anEarlierAnswerIsShownWithItsDate() = runBlocking {
        saveCheckIn(thisMonday, plan = null)
        val threeDaysAgo = TEST_CLOCK.instant().minusSeconds(3 * 24 * 3600L).toEpochMilli()
        reply = BackendResult.Cached(sampleResponse, fetchedAtMillis = threeDaysAgo)

        val vm = viewModel()

        assertEquals(ReviewContent.FromBackend(sampleResponse, cachedOn = LocalDate.of(2026, 12, 9)), vm.state.value.review)
    }

    @Test
    fun anEarlierAnswerFromLastWeekIsNotShownAsThisWeeksReview() = runBlocking {
        saveCheckIn(thisMonday, plan = null)
        val lastSunday = thisMonday.minusDays(1).atTime(20, 0).atZone(TEST_CLOCK.zone).toInstant().toEpochMilli()
        reply = BackendResult.Cached(sampleResponse, fetchedAtMillis = lastSunday)

        val vm = viewModel()

        assertEquals(ReviewContent.Local(tasksDone = 4), vm.state.value.review)
    }

    @Test
    fun ownPlanIsClampedToTheContractLimit() = runBlocking {
        saveCheckIn(thisMonday, plan = null)
        val vm = viewModel()

        vm.updateOwnPlan("x".repeat(200))
        assertEquals(ContractLimits.LAST_PLAN_MAX, vm.state.value.ownPlan.length)

        vm.savePlan("  " + "y".repeat(200))
        settle()
        assertEquals("y".repeat(ContractLimits.LAST_PLAN_MAX), streak.checkIn(thisMonday)!!.ifThenPlan)
    }

    @Test
    fun weekStartComesFromTheInjectedClock() = runBlocking {
        // Monday 2026-12-14 at 02:00 local still belongs to Sunday's usage day, so to the week of 7 December.
        val earlyMonday = Clock.fixed(Instant.parse("2026-12-14T00:00:00Z"), ZoneId.of("Europe/Bucharest"))
        val vm = viewModel(earlyMonday)

        vm.answerAll()
        vm.submitCheckIn()
        settle()

        assertTrue(streak.checkIn(thisMonday) != null)
        assertNull(streak.checkIn(thisMonday.plusWeeks(1)))
    }

    @Test
    fun aFailingRequestStillShowsTheFallback() = runBlocking {
        saveCheckIn(thisMonday, plan = null)
        val vm = WeeklyReviewViewModel(
            streak = streak,
            buildRequest = { throw IllegalStateException("database closed") },
            fetchReview = { reply },
            clock = TEST_CLOCK,
            scope = CoroutineScope(job + Dispatchers.Unconfined),
        )
        settle()

        assertEquals(ReviewContent.Local(tasksDone = null), vm.state.value.review)
    }
}
