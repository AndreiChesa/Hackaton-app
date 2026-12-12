package com.example.wellness_phone.ui.onboarding

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.wellness_phone.R
import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.DetectionThresholds.TASK_DURATION_CHOICES_MINUTES
import com.example.wellness_phone.detection.bedtimeChoices
import com.example.wellness_phone.detection.budgetChoices
import com.example.wellness_phone.detection.windDownFor
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
fun StepColumn(title: String, text: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ITEM_SPACING),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(text, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}

@Composable
fun WelcomeStep() {
    StepColumn(stringResource(R.string.onboarding_welcome_title), stringResource(R.string.onboarding_welcome_text)) {
        Text(stringResource(R.string.onboarding_welcome_privacy), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun AppsStep(state: OnboardingUiState, onLoad: suspend () -> Unit, onToggle: (String) -> Unit) {
    LaunchedEffect(Unit) { onLoad() }
    Column(verticalArrangement = Arrangement.spacedBy(ITEM_SPACING)) {
        Text(stringResource(R.string.onboarding_apps_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.onboarding_apps_text), style = MaterialTheme.typography.bodyLarge)
        if (!state.appsLoaded) Text(stringResource(R.string.onboarding_apps_loading))
        LazyColumn {
            items(state.installedApps, key = { it.packageName }) { app ->
                AppRow(app, checked = app.packageName in state.taggedPackages, onToggle = onToggle)
            }
        }
    }
}

@Composable
private fun AppRow(app: InstalledApp, checked: Boolean, onToggle: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onToggle(app.packageName) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle(app.packageName) })
        Text(app.label)
    }
}

@Composable
fun InterestsStep(interests: List<String>, onAdd: (String) -> Unit, onRemove: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    StepColumn(stringResource(R.string.onboarding_interests_title), stringResource(R.string.onboarding_interests_text)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.onboarding_interest_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { onAdd(name); name = "" }, enabled = name.isNotBlank()) {
            Text(stringResource(R.string.onboarding_add))
        }
        interests.forEach { interest -> RemovableRow(interest) { onRemove(interest) } }
    }
}

@Composable
fun TasksStep(tasks: List<DraftTask>, onAdd: (String, Int) -> Unit, onRemove: (DraftTask) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var duration by rememberSaveable { mutableIntStateOf(TASK_DURATION_CHOICES_MINUTES.first()) }
    StepColumn(stringResource(R.string.onboarding_tasks_title), stringResource(R.string.onboarding_tasks_text)) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.onboarding_task_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DurationChips(selected = duration, onSelect = { duration = it })
        Button(onClick = { onAdd(title, duration); title = "" }, enabled = title.isNotBlank()) {
            Text(stringResource(R.string.onboarding_add))
        }
        tasks.forEach { task ->
            RemovableRow(stringResource(R.string.onboarding_task_item, task.title, task.durationMinutes)) { onRemove(task) }
        }
    }
}

@Composable
private fun DurationChips(selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(ITEM_SPACING)) {
        TASK_DURATION_CHOICES_MINUTES.forEach { minutes ->
            FilterChip(
                selected = minutes == selected,
                onClick = { onSelect(minutes) },
                label = { Text(stringResource(R.string.onboarding_task_duration, minutes)) },
            )
        }
    }
}

@Composable
private fun RemovableRow(text: String, onRemove: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, modifier = Modifier.weight(1f))
        TextButton(onClick = onRemove) { Text(stringResource(R.string.onboarding_remove)) }
    }
}

@Composable
fun EveningStep(state: OnboardingUiState, onBedtime: (LocalTime) -> Unit, onBudget: (Int) -> Unit) {
    StepColumn(stringResource(R.string.onboarding_evening_title), stringResource(R.string.onboarding_bedtime_label)) {
        BedtimePicker(state.bedtime, onBedtime)
        state.bedtime?.let { bedtime ->
            Text(stringResource(R.string.onboarding_wind_down_line, windDownFor(bedtime).format(CLOCK_TIME_FORMAT)))
        }
        BudgetSlider(state.dailyBudgetMinutes, onBudget)
    }
}

@Composable
private fun BedtimePicker(bedtime: LocalTime?, onBedtime: (LocalTime) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(bedtime?.format(CLOCK_TIME_FORMAT) ?: stringResource(R.string.onboarding_bedtime_choose))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            bedtimeChoices().forEach { choice ->
                DropdownMenuItem(
                    text = { Text(bedtimeLabel(choice)) },
                    onClick = { onBedtime(choice); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun bedtimeLabel(choice: LocalTime): String {
    val time = choice.format(CLOCK_TIME_FORMAT)
    if (choice != DetectionThresholds.DEFAULT_BEDTIME) return time
    return stringResource(R.string.onboarding_bedtime_suggested, time)
}

@Composable
private fun BudgetSlider(minutes: Int, onBudget: (Int) -> Unit) {
    val choices = remember { budgetChoices() }
    Text(stringResource(R.string.onboarding_budget_label, minutes), style = MaterialTheme.typography.titleMedium)
    Slider(
        value = choices.indexOf(minutes).toFloat(),
        onValueChange = { onBudget(choices[it.roundToInt()]) },
        valueRange = 0f..choices.lastIndex.toFloat(),
        // Slider steps are the stops between the two ends.
        steps = choices.size - 2,
    )
    Text(stringResource(R.string.onboarding_budget_text), style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun FinishStep(
    state: OnboardingUiState,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    onRetryMonitor: () -> Unit,
    onContinue: () -> Unit,
) {
    if (state.finishProblem == FinishProblem.MONITOR_NOT_STARTED) {
        MonitorNotStarted(onRetryMonitor, onContinue)
        return
    }
    val notSaved = state.finishProblem == FinishProblem.NOT_SAVED
    StepColumn(stringResource(R.string.onboarding_finish_title), stringResource(R.string.onboarding_finish_text)) {
        if (PermissionKind.USAGE_ACCESS !in state.grantedPermissions) {
            Text(stringResource(R.string.onboarding_finish_no_usage))
        }
        if (notSaved) {
            Text(stringResource(R.string.onboarding_finish_not_saved), color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = onFinish,
            enabled = state.hasRequiredChoices && !state.finishing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(if (notSaved) R.string.onboarding_try_again else R.string.onboarding_finish_button))
        }
        TextButton(onClick = onBack) { Text(stringResource(R.string.onboarding_back)) }
    }
}

@Composable
private fun MonitorNotStarted(onRetry: () -> Unit, onContinue: () -> Unit) {
    StepColumn(
        stringResource(R.string.onboarding_monitor_not_started_title),
        stringResource(R.string.onboarding_monitor_not_started_text),
    ) {
        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.onboarding_try_again))
        }
        TextButton(onClick = onContinue) { Text(stringResource(R.string.onboarding_next)) }
    }
}
