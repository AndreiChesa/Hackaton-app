package com.example.wellness_phone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.components.TaskStatusPill
import com.example.wellness_phone.viewmodel.MapUiState
import com.example.wellness_phone.viewmodel.UserTaskItem

private val CardShape = RoundedCornerShape(18.dp)

/** Tasks tab backed by Room's `tasks` and `task_completions` tables (#4, #12). */
@Composable
fun TasksScreen(
    state: MapUiState,
    onAddTask: (title: String, durationMinutes: Int) -> Unit,
    onMarkDone: (taskId: Long) -> Unit,
    onArchiveTask: (taskId: Long) -> Unit,
    onOpenOnMap: (taskId: Long) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // One item, so a switched-off streak (renders nothing) leaves no extra list spacing.
            item {
                Column {
                    header()
                    TasksHeader(
                        state = state,
                        onAddClick = { showAddDialog = true },
                    )
                }
            }

            if (state.userTasks.isEmpty()) {
                item { EmptyTasksCard() }
            } else {
                items(state.userTasks, key = { it.id }) { task ->
                    UserTaskCard(
                        task = task,
                        onMarkDone = { onMarkDone(task.id) },
                        onArchive = { onArchiveTask(task.id) },
                        onOpenOnMap = { onOpenOnMap(task.id) },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onConfirm = { title, duration ->
                showAddDialog = false
                onAddTask(title, duration)
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

@Composable
private fun TasksHeader(
    state: MapUiState,
    onAddClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)) {
        Text(
            text = stringResource(R.string.tasks_eyebrow),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.tasks_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onAddClick) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.tasks_add_button))
            }
        }
        Text(
            text = stringResource(R.string.tasks_completed_count, state.activeTaskCount, state.completedTaskCount),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.tasks_im_here_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun UserTaskCard(
    task: UserTaskItem,
    onMarkDone: () -> Unit,
    onArchive: () -> Unit,
    onOpenOnMap: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(if (task.place != null) Modifier.clickable(onClick = onOpenOnMap) else Modifier)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TaskStatusPill(isCompleted = task.isCompleted)
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.tasks_duration_min, task.durationMinutes),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            IconButton(onClick = onArchive, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.tasks_delete_cd, task.title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Text(
            text = task.title,
            color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )

        task.place?.let { place ->
            Text(place.name, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }

        TaskCardActions(task, onMarkDone, onOpenOnMap)
    }
}

@Composable
private fun TaskCardActions(task: UserTaskItem, onMarkDone: () -> Unit, onOpenOnMap: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!task.isCompleted) {
            OutlinedButton(onClick = onMarkDone) {
                Text(stringResource(R.string.tasks_mark_done))
            }
        }
        if (task.place != null) {
            TextButton(onClick = onOpenOnMap) {
                Text(stringResource(R.string.tasks_view_on_map))
            }
        }
    }
}

@Composable
private fun EmptyTasksCard() {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.tasks_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.tasks_empty_body),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun AddTaskDialog(
    onConfirm: (title: String, durationMinutes: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("15") }
    val duration = durationText.toIntOrNull()
    val canConfirm = title.trim().isNotEmpty() && duration != null && duration > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tasks_add_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.tasks_add_dialog_placeholder)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.tasks_add_dialog_duration)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title, duration ?: 15) }, enabled = canConfirm) {
                Text(stringResource(R.string.add_pref_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.add_pref_cancel))
            }
        },
    )
}
