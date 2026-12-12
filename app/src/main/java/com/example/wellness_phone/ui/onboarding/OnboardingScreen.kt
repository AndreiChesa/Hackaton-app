package com.example.wellness_phone.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.example.wellness_phone.R

@Composable
fun OnboardingRoute() {
    val activity = LocalContext.current as ComponentActivity
    val viewModel = remember(activity) {
        ViewModelProvider(activity, OnboardingViewModel.factory(activity))[OnboardingViewModel::class.java]
    }
    OnboardingScreen(viewModel)
}

@Composable
private fun OnboardingScreen(viewModel: OnboardingViewModel) {
    val state by viewModel.state.collectAsState()
    BackHandler(enabled = state.step != OnboardingStep.WELCOME) { viewModel.back() }
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(SCREEN_PADDING)) {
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
        OnboardingStep.EVENING -> EveningStep(state, viewModel::setBedtime, viewModel::setDailyBudget)
        OnboardingStep.PERMISSIONS -> PermissionsStep(state, viewModel)
        OnboardingStep.FINISH -> FinishStep(state, onBack = viewModel::back, onFinish = viewModel::onFinishClicked)
    }
}

@Composable
private fun StepNavigation(state: OnboardingUiState, onBack: () -> Unit, onNext: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = ITEM_SPACING)) {
        if (state.step != OnboardingStep.WELCOME) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.onboarding_back)) }
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(onClick = onNext, enabled = state.canContinue) { Text(stringResource(R.string.onboarding_next)) }
    }
}

val SCREEN_PADDING = 24.dp
val ITEM_SPACING = 12.dp
