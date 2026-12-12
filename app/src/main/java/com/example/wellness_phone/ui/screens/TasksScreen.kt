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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.backend.Suggestion
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.viewmodel.MapUiState
import com.example.wellness_phone.viewmodel.UserTaskItem

private val GroupShape = RoundedCornerShape(24.dp)
private val SCREEN_PADDING = 24.dp
private val SECTION_GAP = 24.dp
private val ROW_ICON_SLOT = 48.dp
private const val DEFAULT_TASK_MINUTES = 15

/** Tasks tab backed by Room's `tasks` and `task_completions` tables (#4, #12). */
@Composable
fun TasksScreen(
    state: MapUiState,
    suggestions: List<Suggestion>,
    onAddSuggestion: (Suggestion) -> Unit,
    onAddTask: (title: String, durationMinutes: Int) -> Unit,
    onEditTask: (taskId: Long, title: String, durationMinutes: Int) -> Unit,
    onMarkDone: (taskId: Long) -> Unit,
    onArchiveTask: (taskId: Long) -> Unit,
    onOpenOnMap: (taskId: Long) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var taskBeingEdited by remember { mutableStateOf<UserTaskItem?>(null) }
    val actions = TaskRowActions(
        onMarkDone = onMarkDone,
        onEdit = { taskBeingEdited = it },
        onArchive = onArchiveTask,
        onOpenOnMap = onOpenOnMap,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = SCREEN_PADDING, vertical = SCREEN_PADDING),
            verticalArrangement = Arrangement.spacedBy(SECTION_GAP),
            modifier = Modifier.fillMaxSize(),
        ) {
            // One item, so the parts of the header that render nothing leave no extra list spacing.
            item { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { header() } }
            item { TasksHeading(onAddClick = { showAddDialog = true }) }
            item { TaskGroup(state.userTasks, actions) }
            if (suggestions.isNotEmpty()) {
                item { SuggestionsSection(suggestions, onAdd = onAddSuggestion) }
            }
        }
    }

    if (showAddDialog) {
        TaskDialog(
            dialogTitle = stringResource(R.string.tasks_add_dialog_title),
            confirmLabel = stringResource(R.string.add_pref_confirm),
            onConfirm = { title, duration ->
                showAddDialog = false
                onAddTask(title, duration)
            },
            onDismiss = { showAddDialog = false },
        )
    }

    taskBeingEdited?.let { task ->
        TaskDialog(
            dialogTitle = stringResource(R.string.tasks_edit_dialog_title),
            confirmLabel = stringResource(R.string.tasks_save),
            initialTitle = task.title,
            initialDurationMinutes = task.durationMinutes,
            onConfirm = { title, duration ->
                taskBeingEdited = null
                onEditTask(task.id, title, duration)
            },
            onDismiss = { taskBeingEdited = null },
        )
    }
}

private class TaskRowActions(
    val onMarkDone: (Long) -> Unit,
    val onEdit: (UserTaskItem) -> Unit,
    val onArchive: (Long) -> Unit,
    val onOpenOnMap: (Long) -> Unit,
)

// Add task is the tab's one filled action.
@Composable
private fun TasksHeading(onAddClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.tasks_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onAddClick) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.tasks_add_button))
        }
    }
}

// The tasks share one soft container with rows, instead of a box per task.
@Composable
private fun TaskGroup(tasks: List<UserTaskItem>, actions: TaskRowActions) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GroupShape)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        if (tasks.isEmpty()) {
            EmptyTasks()
            return@Column
        }
        tasks.forEachIndexed { index, task ->
            if (index > 0) HorizontalDivider(Modifier.padding(start = ROW_ICON_SLOT + 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
            TaskRow(task, actions)
        }
    }
}

@Composable
private fun TaskRow(task: UserTaskItem, actions: TaskRowActions) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (task.place != null) Modifier.clickable { actions.onOpenOnMap(task.id) } else Modifier)
            .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    ) {
        TaskStateIcon(task, onMarkDone = { actions.onMarkDone(task.id) })
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            TaskMeta(task)
        }
        TaskMenu(task, actions)
    }
}

// Done shows a sage check and the word "Completed"; to do is an empty circle you can tap. Shape, not colour, tells them apart.
@Composable
private fun TaskStateIcon(task: UserTaskItem, onMarkDone: () -> Unit) {
    Box(Modifier.size(ROW_ICON_SLOT), contentAlignment = Alignment.Center) {
        if (task.isCompleted) {
            Icon(painterResource(R.drawable.ic_check_circle), contentDescription = null, tint = ExtendedTheme.colors.success)
        } else {
            IconButton(onClick = onMarkDone) {
                Icon(
                    painterResource(R.drawable.ic_circle_outline),
                    contentDescription = stringResource(R.string.tasks_mark_done_cd, task.title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TaskMeta(task: UserTaskItem) {
    val duration = stringResource(R.string.tasks_duration_min, task.durationMinutes)
    val details = task.place?.let { stringResource(R.string.tasks_meta_place, duration, it.name) } ?: duration
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (task.isCompleted) {
            Text(
                stringResource(R.string.tasks_status_completed),
                style = MaterialTheme.typography.labelMedium,
                color = ExtendedTheme.colors.success,
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// Less frequent actions live in one menu, so each row stays quiet.
@Composable
private fun TaskMenu(task: UserTaskItem, actions: TaskRowActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.tasks_more_cd, task.title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.tasks_edit)) }, onClick = {
                open = false
                actions.onEdit(task)
            })
            if (task.place != null) {
                DropdownMenuItem(text = { Text(stringResource(R.string.tasks_view_on_map)) }, onClick = {
                    open = false
                    actions.onOpenOnMap(task.id)
                })
            }
            DropdownMenuItem(text = { Text(stringResource(R.string.tasks_delete)) }, onClick = {
                open = false
                actions.onArchive(task.id)
            })
        }
    }
}

@Composable
private fun EmptyTasks() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(SCREEN_PADDING)) {
        Text(stringResource(R.string.tasks_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.tasks_empty_body),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

// Suggestions are plain rows under a heading, so they read as ideas, not as more tasks.
@Composable
private fun SuggestionsSection(
    suggestions: List<Suggestion>,
    onAdd: (Suggestion) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.tasks_suggestions_title), style = MaterialTheme.typography.titleMedium)
        suggestions.forEach { suggestion ->
            SuggestionRow(suggestion, onAdd = { onAdd(suggestion) })
        }
    }
}

@Composable
private fun SuggestionRow(
    suggestion: Suggestion,
    onAdd: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(suggestion.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.tasks_suggestion_details, suggestion.durationMinutes, suggestion.description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        IconButton(onClick = onAdd) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.tasks_suggestion_add_cd, suggestion.title),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun TaskDialog(
    dialogTitle: String,
    confirmLabel: String,
    onConfirm: (title: String, durationMinutes: Int) -> Unit,
    onDismiss: () -> Unit,
    initialTitle: String = "",
    initialDurationMinutes: Int = DEFAULT_TASK_MINUTES,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var durationText by remember { mutableStateOf(initialDurationMinutes.toString()) }
    val duration = durationText.toIntOrNull()
    val canConfirm = title.trim().isNotEmpty() && duration != null && duration > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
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
            TextButton(onClick = { onConfirm(title, duration ?: DEFAULT_TASK_MINUTES) }, enabled = canConfirm) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.add_pref_cancel))
            }
        },
    )
}
