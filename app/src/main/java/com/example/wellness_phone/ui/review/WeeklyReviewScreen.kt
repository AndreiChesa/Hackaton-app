package com.example.wellness_phone.ui.review

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.backend.ContractLimits
import com.example.wellness_phone.backend.WeeklyReviewResponse
import com.example.wellness_phone.ui.components.Hairline
import com.example.wellness_phone.ui.theme.DuskHeader
import com.example.wellness_phone.ui.theme.Spacing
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

// Weekly check-in, review and if-then plan (#18). onDone is called once the plan is saved or skipped,
// onClose when the user leaves early. isActive: hidden tabs stay composed, so Back is only taken while shown.
@Composable
fun WeeklyReviewScreen(onDone: () -> Unit, onClose: () -> Unit = onDone, isActive: Boolean = true) {
    val viewModel = rememberWeeklyReviewViewModel()
    val state by viewModel.state.collectAsState()
    var confirmingDiscard by rememberSaveable { mutableStateOf(false) }
    val requestClose = { if (shouldConfirmDiscard(state)) confirmingDiscard = true else onClose() }
    if (state.step == ReviewStep.DONE) {
        LaunchedEffect(Unit) { onDone() }
    }
    BackHandler(enabled = isActive) { requestClose() }
    // Insets go through padding, which skips what a parent already padded, so the bar never leaves room twice.
    Scaffold(
        modifier = Modifier.safeDrawingPadding(),
        contentWindowInsets = WindowInsets(0),
        topBar = { ReviewTopBar(onBack = requestClose) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            when (state.step) {
                ReviewStep.LOADING, ReviewStep.DONE -> LoadingRow()
                ReviewStep.CHECK_IN -> CheckInStep(state, viewModel::answer, viewModel::submitCheckIn)
                ReviewStep.REVIEW -> ReviewStepContent(state, viewModel::goToPlan)
                ReviewStep.PLAN -> PlanStep(state, viewModel::updateOwnPlan, viewModel::savePlan, viewModel::skipPlan)
            }
        }
    }
    if (confirmingDiscard) {
        DiscardDialog(
            onDiscard = {
                confirmingDiscard = false
                onClose()
            },
            onKeep = { confirmingDiscard = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewTopBar(onBack: () -> Unit) {
    TopAppBar(
        windowInsets = WindowInsets(0),
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        title = { Text(stringResource(R.string.review_title), modifier = Modifier.semantics { heading() }) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.review_back_cd))
            }
        },
    )
}

@Composable
private fun DiscardDialog(onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.review_discard_title)) },
        text = { Text(stringResource(R.string.review_discard_text)) },
        confirmButton = { TextButton(onClick = onDiscard) { Text(stringResource(R.string.review_discard_confirm)) } },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(R.string.review_discard_keep)) } },
    )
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
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
        if (!reducedMotion) CircularProgressIndicator()
        Text(stringResource(R.string.review_loading), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun CheckInStep(state: WeeklyReviewState, onAnswer: (CheckInQuestion, Int) -> Unit, onSubmit: () -> Unit) {
    Text(
        stringResource(R.string.review_check_in_intro),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    CheckInQuestion.entries.forEach { question ->
        Hairline()
        Question(question, state.answers[question]) { onAnswer(question, it) }
    }
    Button(onClick = onSubmit, enabled = state.canSubmit, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.review_submit))
    }
}

// No card per question: hairlines between them are enough.
@Composable
private fun Question(question: CheckInQuestion, selected: Int?, onSelect: (Int) -> Unit) {
    val text = QUESTION_TEXTS.getValue(question)
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.s)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(stringResource(text.question), style = MaterialTheme.typography.bodyLarge)
            scaleRows(question.range).forEach { row ->
                ScaleRow(row, question, text, selected, onSelect)
            }
            // The end labels are read with the first and last buttons, so they are hidden from screen readers here.
            Row(
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(text.low), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(text.high), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ScaleRow(row: List<Int>, question: CheckInQuestion, text: QuestionText, selected: Int?, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        row.forEachIndexed { index, value ->
            val spoken = scaleValueDescription(value, question.range, text)
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, row.size),
                colors = answerColors(),
                icon = {},
                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = spoken },
            ) { Text(value.toString()) }
        }
    }
}

@Composable
private fun scaleValueDescription(value: Int, range: IntRange, text: QuestionText): String {
    val position = stringResource(R.string.review_scale_position, value, range.last)
    val withEnd = when (scaleEnd(value, range)) {
        ScaleEnd.LOW -> stringResource(R.string.review_scale_with_label, position, stringResource(text.low))
        ScaleEnd.HIGH -> stringResource(R.string.review_scale_with_label, position, stringResource(text.high))
        null -> position
    }
    return stringResource(R.string.review_scale_description, withEnd, stringResource(text.question))
}

// The chosen answer is filled sage and the others are outlined, so the choice still shows on a gray screen.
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
        Text(
            stringResource(R.string.review_cached_note, date),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val response: WeeklyReviewResponse = review.response
    ReviewSection(stringResource(R.string.review_section_week)) {
        Text(response.summary, style = MaterialTheme.typography.bodyLarge)
    }
    ReviewSection(stringResource(R.string.review_section_minutes)) {
        Text(response.gridInsight, style = MaterialTheme.typography.bodyLarge)
        Text(
            pluralStringResource(R.plurals.review_minutes_reclaimed, response.minutesReclaimed, response.minutesReclaimed),
            style = MaterialTheme.typography.titleLarge,
        )
    }
    ReviewSection(stringResource(R.string.review_section_next)) {
        Text(response.suggestion.text, style = MaterialTheme.typography.bodyLarge)
        Text(response.suggestion.reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LocalReview(tasksDone: Int?) {
    ReviewSection(stringResource(R.string.review_section_week)) {
        Text(stringResource(R.string.review_local_thanks), style = MaterialTheme.typography.bodyLarge)
        tasksDone?.let {
            Text(pluralStringResource(R.plurals.review_local_tasks_done, it, it), style = MaterialTheme.typography.bodyLarge)
        }
        Text(stringResource(R.string.review_local_online), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// A section is a hairline, a heading and its lines; no tinted box.
@Composable
private fun ReviewSection(title: String, content: @Composable () -> Unit) {
    Hairline()
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
private fun PlanStep(
    state: WeeklyReviewState,
    onOwnPlanChange: (String) -> Unit,
    onSave: (String) -> Unit,
    onSkip: () -> Unit,
) {
    Text(
        stringResource(R.string.review_plan_title),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.review_plan_intro), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val choices = state.suggestedPlans.ifEmpty { stringArrayResource(R.array.review_local_plans).toList() }
    choices.forEach { plan ->
        OutlinedCard(
            onClick = { onSave(plan) },
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.background),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(plan, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(Spacing.m))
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
