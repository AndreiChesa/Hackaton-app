package com.example.wellness_phone.ui.review

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.backend.ContractLimits
import com.example.wellness_phone.backend.WeeklyReviewResponse
import com.example.wellness_phone.ui.theme.DuskHeader
import com.example.wellness_phone.ui.theme.rememberReducedMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

private data class QuestionText(val question: Int, val low: Int, val high: Int)

private val QUESTION_TEXTS = mapOf(
    CheckInQuestion.FELT_CONTROL to
        QuestionText(R.string.review_q_felt_control, R.string.review_q_felt_control_low, R.string.review_q_felt_control_high),
    CheckInQuestion.FOCUS to QuestionText(R.string.review_q_focus, R.string.review_q_focus_low, R.string.review_q_focus_high),
    CheckInQuestion.NIGHTS_SLEEP_DELAYED to
        QuestionText(R.string.review_q_nights, R.string.review_q_nights_low, R.string.review_q_nights_high),
    CheckInQuestion.WEEK_MOOD to
        QuestionText(R.string.review_q_week_mood, R.string.review_q_week_mood_low, R.string.review_q_week_mood_high),
    CheckInQuestion.OFFLINE_SATISFACTION to
        QuestionText(R.string.review_q_offline, R.string.review_q_offline_low, R.string.review_q_offline_high),
)

// Weekly check-in, review and if-then plan (#18). onDone is called once the plan is saved or skipped.
@Composable
fun WeeklyReviewScreen(onDone: () -> Unit) {
    val viewModel = rememberWeeklyReviewViewModel()
    val state by viewModel.state.collectAsState()
    if (state.step == ReviewStep.DONE) {
        LaunchedEffect(Unit) { onDone() }
    }
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.review_title), style = MaterialTheme.typography.headlineMedium)
            when (state.step) {
                ReviewStep.LOADING, ReviewStep.DONE -> LoadingRow()
                ReviewStep.CHECK_IN -> CheckInStep(state, viewModel::answer, viewModel::submitCheckIn)
                ReviewStep.REVIEW -> ReviewStepContent(state, viewModel::goToPlan)
                ReviewStep.PLAN -> PlanStep(state, viewModel::updateOwnPlan, viewModel::savePlan, viewModel::skipPlan)
            }
        }
    }
}

// A fresh key per opening, so a finished review does not come back; rotation keeps the same one.
@Composable
private fun rememberWeeklyReviewViewModel(): WeeklyReviewViewModel {
    val context = LocalContext.current
    val key = rememberSaveable { UUID.randomUUID().toString() }
    return remember(key) {
        val container = context.appContainer
        val factory = viewModelFactory {
            initializer {
                WeeklyReviewViewModel(
                    streak = container.streakRepository,
                    buildRequest = container.backendRequests::weeklyReview,
                    fetchReview = container.backendClient::weeklyReview,
                    clock = container.clock,
                    scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
                )
            }
        }
        ViewModelProvider(context.findActivity(), factory)[key, WeeklyReviewViewModel::class.java]
    }
}

private fun Context.findActivity(): ComponentActivity = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> error("WeeklyReviewScreen needs a ComponentActivity")
}

@Composable
private fun LoadingRow() {
    // The spinner loops forever, so it is left out when the system asks for no animations; the words say it is loading.
    val reducedMotion = rememberReducedMotion()
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!reducedMotion) CircularProgressIndicator()
        Text(stringResource(R.string.review_loading), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun CheckInStep(state: WeeklyReviewState, onAnswer: (CheckInQuestion, Int) -> Unit, onSubmit: () -> Unit) {
    Text(stringResource(R.string.review_check_in_intro), style = MaterialTheme.typography.bodyLarge)
    CheckInQuestion.entries.forEach { question ->
        QuestionCard(question, state.answers[question]) { onAnswer(question, it) }
    }
    Button(onClick = onSubmit, enabled = state.canSubmit, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.review_submit))
    }
}

@Composable
private fun QuestionCard(question: CheckInQuestion, selected: Int?, onSelect: (Int) -> Unit) {
    val text = QUESTION_TEXTS.getValue(question)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(text.question), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val values = question.range.toList()
                values.forEachIndexed { index, value ->
                    SegmentedButton(
                        selected = value == selected,
                        onClick = { onSelect(value) },
                        shape = SegmentedButtonDefaults.itemShape(index, values.size),
                        colors = answerColors(),
                        icon = {},
                    ) { Text(value.toString()) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(text.low), style = MaterialTheme.typography.labelMedium)
                Text(stringResource(text.high), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

// The chosen answer is filled teal and the others are outlined, so the choice still shows on a gray screen.
@Composable
private fun answerColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primary,
    activeContentColor = MaterialTheme.colorScheme.onPrimary,
    activeBorderColor = MaterialTheme.colorScheme.primary,
    inactiveContainerColor = Color.Transparent,
)

@Composable
private fun ReviewStepContent(state: WeeklyReviewState, onPlan: () -> Unit) {
    DuskHeader(stringResource(R.string.review_milestone), icon = R.drawable.ic_flag)
    state.lastWeekPlan?.let {
        Text(stringResource(R.string.review_last_week_plan, it), style = MaterialTheme.typography.bodyLarge)
    }
    when (val review = state.review) {
        ReviewContent.Loading -> {
            LoadingRow()
            return
        }
        is ReviewContent.FromBackend -> BackendReview(review)
        is ReviewContent.Local -> LocalReview(review.tasksDone)
    }
    Button(onClick = onPlan, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.review_to_plan)) }
}

// Order from #18: check-in and tasks first, minutes second, then the suggestion.
@Composable
private fun BackendReview(review: ReviewContent.FromBackend) {
    review.cachedOn?.let {
        val date = it.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        Text(stringResource(R.string.review_cached_note, date), style = MaterialTheme.typography.labelMedium)
    }
    val response: WeeklyReviewResponse = review.response
    ReviewCard(stringResource(R.string.review_section_week)) {
        Text(response.summary, style = MaterialTheme.typography.bodyLarge)
    }
    ReviewCard(stringResource(R.string.review_section_minutes)) {
        Text(response.gridInsight, style = MaterialTheme.typography.bodyLarge)
        Text(
            pluralStringResource(R.plurals.review_minutes_reclaimed, response.minutesReclaimed, response.minutesReclaimed),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    ReviewCard(stringResource(R.string.review_section_next)) {
        Text(response.suggestion.text, style = MaterialTheme.typography.bodyLarge)
        Text(response.suggestion.reason, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LocalReview(tasksDone: Int?) {
    ReviewCard(stringResource(R.string.review_section_week)) {
        Text(stringResource(R.string.review_local_thanks), style = MaterialTheme.typography.bodyLarge)
        tasksDone?.let {
            Text(pluralStringResource(R.plurals.review_local_tasks_done, it, it), style = MaterialTheme.typography.bodyLarge)
        }
        Text(stringResource(R.string.review_local_online), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ReviewCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun PlanStep(
    state: WeeklyReviewState,
    onOwnPlanChange: (String) -> Unit,
    onSave: (String) -> Unit,
    onSkip: () -> Unit,
) {
    Text(stringResource(R.string.review_plan_title), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.review_plan_intro), style = MaterialTheme.typography.bodyLarge)
    val choices = state.suggestedPlans.ifEmpty { stringArrayResource(R.array.review_local_plans).toList() }
    choices.forEach { plan ->
        OutlinedCard(onClick = { onSave(plan) }, modifier = Modifier.fillMaxWidth()) {
            Text(plan, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
        }
    }
    OutlinedTextField(
        value = state.ownPlan,
        onValueChange = onOwnPlanChange,
        label = { Text(stringResource(R.string.review_plan_own_label)) },
        supportingText = {
            Text(stringResource(R.string.review_plan_counter, state.ownPlan.length, ContractLimits.LAST_PLAN_MAX))
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Button(onClick = { onSave(state.ownPlan) }, enabled = state.ownPlan.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.review_plan_save))
    }
    TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.review_plan_skip)) }
}
