package com.example.wellness_phone.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel) {
    val state by viewModel.state.collectAsState()
    BackHandler(enabled = state.step != OnboardingStep.WELCOME && !state.finishing) { viewModel.back() }
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(SCREEN_PADDING)) {
            stepProgress(state.step)?.let { StepProgressHeader(it) }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                StepContent(state, viewModel)
            }
            if (state.step != OnboardingStep.FINISH) {
                StepNavigation(state, onBack = viewModel::back, onNext = viewModel::next)
            }
        }
    }
}

@Composable
private fun StepContent(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    when (state.step) {
        OnboardingStep.WELCOME -> WelcomeStep()
        OnboardingStep.APPS -> AppsStep(state, viewModel::loadApps, viewModel::toggleApp)
        OnboardingStep.INTERESTS -> InterestsStep(state.interests, viewModel::addInterest, viewModel::removeInterest)
        OnboardingStep.TASKS -> TasksStep(state.tasks, viewModel::addTask, viewModel::removeTask)
        OnboardingStep.EVENING -> EveningStep(state, viewModel::setBedtime)
        OnboardingStep.PERMISSIONS -> PermissionsStep(state, viewModel)
        OnboardingStep.FINISH -> FinishStep(
            state,
            onBack = viewModel::back,
            onFinish = viewModel::onFinishClicked,
            onRetryMonitor = viewModel::retryMonitorStart,
            onContinue = viewModel::dismissFinishProblem,
        )
    }
}

@Composable
private fun StepProgressHeader(progress: StepProgress) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = SCREEN_PADDING),
    ) {
        Text(
            stringResource(R.string.onboarding_step_progress, progress.number, progress.total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // The words above already say where the user is, so the bar is not read out a second time.
        LinearProgressIndicator(
            progress = { progress.number.toFloat() / progress.total },
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        )
    }
}

// At large font the two buttons wrap onto two lines instead of squeezing their labels.
@Composable
private fun StepNavigation(state: OnboardingUiState, onBack: () -> Unit, onNext: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ITEM_SPACING, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(ITEM_SPACING),
        modifier = Modifier.fillMaxWidth().padding(top = ITEM_SPACING),
    ) {
        if (state.step != OnboardingStep.WELCOME) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.onboarding_back)) }
        }
        Button(onClick = onNext, enabled = state.canContinue) { Text(stringResource(R.string.onboarding_next)) }
    }
}

val SCREEN_PADDING = 24.dp
val ITEM_SPACING = 12.dp
