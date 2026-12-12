package com.example.wellness_phone.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wellness_phone.backend.BackendResult
import com.example.wellness_phone.backend.ContractLimits
import com.example.wellness_phone.backend.WeeklyReviewRequest
import com.example.wellness_phone.backend.WeeklyReviewResponse
import com.example.wellness_phone.backend.weekStartOf
import com.example.wellness_phone.data.CHECK_IN_SCALE
import com.example.wellness_phone.data.NIGHTS_SLEEP_DELAYED_RANGE
import com.example.wellness_phone.data.StreakRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

// The five check-in questions of the backend contract (docs/api.md), in the order they are asked.
enum class CheckInQuestion(val range: IntRange) {
    FELT_CONTROL(CHECK_IN_SCALE),
    FOCUS(CHECK_IN_SCALE),
    NIGHTS_SLEEP_DELAYED(NIGHTS_SLEEP_DELAYED_RANGE),
    WEEK_MOOD(CHECK_IN_SCALE),
    OFFLINE_SATISFACTION(CHECK_IN_SCALE),
}

enum class ReviewStep { LOADING, CHECK_IN, REVIEW, PLAN, DONE }

sealed interface ReviewContent {
    data object Loading : ReviewContent

    // cachedOn is null for a fresh answer, otherwise the day the earlier answer was fetched.
    data class FromBackend(val response: WeeklyReviewResponse, val cachedOn: LocalDate?) : ReviewContent

    // The shipped sample or no answer at all: its numbers are not the user's, so only local facts are shown.
    data class Local(val tasksDone: Int?) : ReviewContent
}

data class WeeklyReviewState(
    val step: ReviewStep = ReviewStep.LOADING,
    val answers: Map<CheckInQuestion, Int> = emptyMap(),
    val review: ReviewContent = ReviewContent.Loading,
    val lastWeekPlan: String? = null,
    val ownPlan: String = "",
) {
    val canSubmit: Boolean get() = answers.size == CheckInQuestion.entries.size

    // Empty when the review is local: the screen then offers its own simple templates.
    val suggestedPlans: List<String> get() = (review as? ReviewContent.FromBackend)?.response?.plans.orEmpty()
}

class WeeklyReviewViewModel(
    private val streak: StreakRepository,
    private val buildRequest: suspend () -> WeeklyReviewRequest?,
    private val fetchReview: suspend (WeeklyReviewRequest) -> BackendResult<WeeklyReviewResponse>,
    private val clock: Clock,
    scope: CoroutineScope,
) : ViewModel(scope) {

    private val weekStart: LocalDate = weekStartOf(clock.instant(), clock.zone)
    private val mutableState = MutableStateFlow(WeeklyReviewState())
    val state: StateFlow<WeeklyReviewState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch { load() }
    }

    fun answer(question: CheckInQuestion, value: Int) {
        if (value !in question.range) return
        mutableState.update { it.copy(answers = it.answers + (question to value)) }
    }

    fun submitCheckIn() {
        val current = mutableState.value
        if (current.step != ReviewStep.CHECK_IN || !current.canSubmit) return
        mutableState.update { it.copy(step = ReviewStep.REVIEW, review = ReviewContent.Loading) }
        viewModelScope.launch {
            orNullOnError { saveCheckIn(current.answers, plan = null) }
            loadReview()
        }
    }

    fun goToPlan() {
        mutableState.update { it.copy(step = ReviewStep.PLAN) }
    }

    fun updateOwnPlan(text: String) {
        mutableState.update { it.copy(ownPlan = text.take(ContractLimits.LAST_PLAN_MAX)) }
    }

    fun savePlan(plan: String) {
        val cleanPlan = plan.trim().take(ContractLimits.LAST_PLAN_MAX)
        if (cleanPlan.isEmpty()) return
        viewModelScope.launch {
            orNullOnError { savePlanWithCheckIn(cleanPlan) }
            mutableState.update { it.copy(step = ReviewStep.DONE) }
        }
    }

    fun skipPlan() {
        mutableState.update { it.copy(step = ReviewStep.DONE) }
    }

    private suspend fun load() {
        val lastWeekPlan = orNullOnError { streak.checkIn(weekStart.minusWeeks(1))?.ifThenPlan }
        val thisWeek = orNullOnError { streak.checkIn(weekStart) }
        val step = if (thisWeek == null) ReviewStep.CHECK_IN else ReviewStep.REVIEW
        mutableState.update {
            it.copy(step = step, lastWeekPlan = lastWeekPlan, ownPlan = thisWeek?.ifThenPlan.orEmpty())
        }
        if (thisWeek != null) loadReview()
    }

    private suspend fun loadReview() {
        val request = orNullOnError { buildRequest() }
        val result = request?.let { orNullOnError { fetchReview(it) } } ?: BackendResult.Unavailable
        mutableState.update { it.copy(review = reviewContent(result, request?.tasksDone)) }
    }

    private fun reviewContent(result: BackendResult<WeeklyReviewResponse>, tasksDone: Int?): ReviewContent =
        when (result) {
            is BackendResult.Fresh -> ReviewContent.FromBackend(result.value, cachedOn = null)
            is BackendResult.Cached -> cachedContent(result, tasksDone)
            BackendResult.Unavailable -> ReviewContent.Local(tasksDone)
        }

    // The shipped sample (no fetch time) and an answer kept from another week are not this week's review.
    private fun cachedContent(result: BackendResult.Cached<WeeklyReviewResponse>, tasksDone: Int?): ReviewContent {
        val fetchedAt = result.fetchedAtMillis
        if (fetchedAt == null || !isFromThisWeek(fetchedAt)) return ReviewContent.Local(tasksDone)
        return ReviewContent.FromBackend(result.value, cachedOn = dateOf(fetchedAt))
    }

    // The request is always built for the week the clock is in, so an answer fetched in another week reviewed another check-in.
    private fun isFromThisWeek(fetchedAtMillis: Long): Boolean =
        weekStartOf(Instant.ofEpochMilli(fetchedAtMillis), clock.zone) == weekStart

    private fun dateOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(clock.zone).toLocalDate()

    private suspend fun savePlanWithCheckIn(plan: String) {
        val saved = streak.checkIn(weekStart) ?: return
        val answers = mapOf(
            CheckInQuestion.FELT_CONTROL to saved.feltControl,
            CheckInQuestion.FOCUS to saved.focus,
            CheckInQuestion.NIGHTS_SLEEP_DELAYED to saved.nightsSleepDelayed,
            CheckInQuestion.WEEK_MOOD to saved.weekMood,
            CheckInQuestion.OFFLINE_SATISFACTION to saved.offlineSatisfaction,
        )
        saveCheckIn(answers, plan)
    }

    private suspend fun saveCheckIn(answers: Map<CheckInQuestion, Int>, plan: String?) {
        streak.saveCheckIn(
            weekStart = weekStart,
            feltControl = answers.getValue(CheckInQuestion.FELT_CONTROL),
            focus = answers.getValue(CheckInQuestion.FOCUS),
            nightsSleepDelayed = answers.getValue(CheckInQuestion.NIGHTS_SLEEP_DELAYED),
            weekMood = answers.getValue(CheckInQuestion.WEEK_MOOD),
            offlineSatisfaction = answers.getValue(CheckInQuestion.OFFLINE_SATISFACTION),
            ifThenPlan = plan,
        )
    }

    // No exception from the database or the network may reach the screen.
    private suspend fun <T> orNullOnError(block: suspend () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}
