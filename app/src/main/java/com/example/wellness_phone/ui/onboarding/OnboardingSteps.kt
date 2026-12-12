package com.example.wellness_phone.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.DetectionThresholds.TASK_DURATION_CHOICES_MINUTES
import com.example.wellness_phone.detection.bedtimeChoices
import com.example.wellness_phone.detection.windDownFor
import java.time.LocalTime

@Composable
fun StepColumn(title: String, text: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ITEM_SPACING),
    ) {
        StepTitle(title)
        Text(text, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}

@Composable
private fun StepTitle(title: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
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
    // The title and text are list items, so they scroll away with the list and leave room at large font.
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(ITEM_SPACING)) {
        item { StepTitle(stringResource(R.string.onboarding_apps_title)) }
        item { Text(stringResource(R.string.onboarding_apps_text), style = MaterialTheme.typography.bodyLarge) }
        if (!state.appsLoaded) item { Text(stringResource(R.string.onboarding_apps_loading)) }
        items(state.installedApps, key = { it.packageName }) { app ->
            AppRow(app, checked = app.packageName in state.taggedPackages, onToggle = onToggle)
        }
    }
}

@Composable
private fun AppRow(app: InstalledApp, checked: Boolean, onToggle: (String) -> Unit) {
    // One toggleable row, so a screen reader reads the label and the tick together as one checkbox.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle(app.packageName) }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(app.label, modifier = Modifier.padding(start = ITEM_SPACING))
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
    FlowRow(horizontalArrangement = Arrangement.spacedBy(ITEM_SPACING)) {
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
fun EveningStep(state: OnboardingUiState, onBedtime: (LocalTime) -> Unit) {
    StepColumn(stringResource(R.string.onboarding_evening_title), stringResource(R.string.onboarding_bedtime_label)) {
        BedtimePicker(state.bedtime, onBedtime)
        state.bedtime?.let { bedtime ->
            Text(stringResource(R.string.onboarding_wind_down_line, windDownFor(bedtime).format(CLOCK_TIME_FORMAT)))
        }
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
