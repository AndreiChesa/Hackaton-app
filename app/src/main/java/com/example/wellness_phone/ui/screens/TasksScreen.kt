package com.example.wellness_phone.ui.screens

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.backend.Suggestion
import com.example.wellness_phone.data.TaskPlace
import com.example.wellness_phone.ui.components.Hairline
import com.example.wellness_phone.ui.components.TaskDialog
import com.example.wellness_phone.ui.navigation.ReselectEffect
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.ui.theme.Spacing
import com.example.wellness_phone.viewmodel.MapUiState
import com.example.wellness_phone.viewmodel.UserTaskItem

private val ROW_ICON_SLOT = 48.dp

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
    reselects: Int = 0,
    header: @Composable () -> Unit = {},
    summary: @Composable () -> Unit = {},
    focusTaskId: Long? = null,
    onTaskFocused: () -> Unit = {},
) {
    val listState = rememberLazyListState()
    ReselectEffect(reselects) { listState.animateScrollToItem(0) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingTaskId by rememberSaveable { mutableStateOf<Long?>(null) }
    val actions = TaskRowActions(
        onMarkDone = onMarkDone,
        onEdit = { editingTaskId = it.id },
        onArchive = onArchiveTask,
        onOpenOnMap = onOpenOnMap,
        onFocused = onTaskFocused,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
            modifier = Modifier.fillMaxSize(),
        ) {
            // One item, so the parts of the header that render nothing leave no extra list spacing.
            item { Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) { header() } }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    TasksHeading(onAddClick = { showAddDialog = true })
                    summary()
                }
            }
            item { TaskGroup(state.userTasks, focusTaskId, actions) }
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

    state.userTasks.firstOrNull { it.id == editingTaskId }?.let { task ->
        TaskDialog(
            dialogTitle = stringResource(R.string.tasks_edit_dialog_title),
            confirmLabel = stringResource(R.string.tasks_save),
            initialTitle = task.title,
            initialDurationMinutes = task.durationMinutes,
            onConfirm = { title, duration ->
                editingTaskId = null
                onEditTask(task.id, title, duration)
            },
            onDismiss = { editingTaskId = null },
        )
    }
}

private class TaskRowActions(
    val onMarkDone: (Long) -> Unit,
    val onEdit: (UserTaskItem) -> Unit,
    val onArchive: (Long) -> Unit,
    val onOpenOnMap: (Long) -> Unit,
    val onFocused: () -> Unit,
)

// Add task is the tab's one filled action. At large font the button wraps under the title.
@Composable
private fun TasksHeading(onAddClick: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.tasks_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Button(onClick = onAddClick) { Text(stringResource(R.string.tasks_add_button)) }
    }
}

// The list is the screen's one container: a hairline outline around rows split by hairlines, not a box per task.
@Composable
private fun TaskGroup(tasks: List<UserTaskItem>, focusTaskId: Long?, actions: TaskRowActions) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        if (tasks.isEmpty()) {
            EmptyTasks()
            return@Column
        }
        tasks.forEachIndexed { index, task ->
            if (index > 0) Hairline()
            TaskRow(task, focused = task.id == focusTaskId, actions)
        }
    }
}

@Composable
private fun TaskRow(task: UserTaskItem, focused: Boolean, actions: TaskRowActions) {
    val bringIntoView = remember { BringIntoViewRequester() }
    // The task chosen on the pause screen scrolls into view once, when Tasks opens for it.
    if (focused) {
        LaunchedEffect(task.id) {
            bringIntoView.bringIntoView()
            actions.onFocused()
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .bringIntoViewRequester(bringIntoView)
            .fillMaxWidth()
            .padding(horizontal = Spacing.xs, vertical = Spacing.s),
    ) {
        TaskStateIcon(
            task = task,
            onMarkDone = { actions.onMarkDone(task.id) },
            onOpenOnMap = { actions.onOpenOnMap(task.id) },
        )
        Column(Modifier.weight(1f).padding(horizontal = Spacing.xs)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            TaskMeta(task)
            if (task.place != null) {
                // No side padding, so the link lines up with the title above it.
                TextButton(onClick = { actions.onOpenOnMap(task.id) }, contentPadding = PaddingValues(vertical = Spacing.s)) {
                    Text(stringResource(R.string.tasks_view_on_map))
                }
            }
        }
        TaskMenu(task, actions)
    }
}

// Done shows a check and the word "Done"; place tasks open the map to check in; other tasks tap to mark done.
@Composable
private fun TaskStateIcon(task: UserTaskItem, onMarkDone: () -> Unit, onOpenOnMap: () -> Unit) {
    Box(Modifier.size(ROW_ICON_SLOT), contentAlignment = Alignment.Center) {
        when {
            task.isCompleted -> {
                Icon(painterResource(R.drawable.ic_check_circle), contentDescription = null, tint = ExtendedTheme.colors.success)
            }
            task.place != null -> {
                IconButton(onClick = onOpenOnMap) {
                    Icon(
                        Icons.Filled.Place,
                        contentDescription = stringResource(R.string.tasks_view_on_map),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            else -> {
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
}

@Composable
private fun TaskMeta(task: UserTaskItem) {
    val details = taskMetaText(LocalResources.current, task.durationMinutes, task.place)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), itemVerticalAlignment = Alignment.CenterVertically) {
        if (task.isCompleted) {
            Text(
                stringResource(R.string.tasks_status_completed),
                style = MaterialTheme.typography.bodyMedium,
                color = ExtendedTheme.colors.success,
            )
        }
        Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// "15 min at Gym", or "15 min, pinned on the map" for a spot long-pressed on the map.
fun taskMetaText(resources: Resources, durationMinutes: Int, place: TaskPlace?): String {
    val duration = resources.getString(R.string.tasks_duration_min, durationMinutes)
    return when {
        place == null -> duration
        place.isPinned -> resources.getString(R.string.tasks_meta_pinned, duration)
        else -> resources.getString(R.string.tasks_meta_place, duration, place.name)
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
            DropdownMenuItem(text = { Text(stringResource(R.string.tasks_delete)) }, onClick = {
                open = false
                actions.onArchive(task.id)
            })
        }
    }
}

@Composable
private fun EmptyTasks() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs), modifier = Modifier.padding(Spacing.m)) {
        Text(stringResource(R.string.tasks_empty_title), style = MaterialTheme.typography.bodyLarge)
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
    Column {
        Text(
            stringResource(R.string.tasks_suggestions_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = Spacing.s).semantics { heading() },
        )
        suggestions.forEach { suggestion ->
            Hairline()
            SuggestionRow(suggestion, onAdd = { onAdd(suggestion) })
        }
    }
}

@Composable
private fun SuggestionRow(
    suggestion: Suggestion,
    onAdd: () -> Unit,
) {
    val addLabel = stringResource(R.string.tasks_suggestion_add_cd, suggestion.title)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.s),
    ) {
        Column(Modifier.weight(1f)) {
            Text(suggestion.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.tasks_duration_min, suggestion.durationMinutes),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        TextButton(onClick = onAdd, modifier = Modifier.semantics { contentDescription = addLabel }) {
            Text(stringResource(R.string.add_pref_confirm))
        }
    }
}
