package com.example.wellness_phone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wellness_phone.R
import com.example.wellness_phone.backend.Suggestion
import com.example.wellness_phone.ui.theme.MapBackground
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonGreen
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary
import com.example.wellness_phone.viewmodel.MapUiState
import com.example.wellness_phone.viewmodel.UserTaskItem

private val CardShape = RoundedCornerShape(18.dp)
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MapBackground)
            .safeDrawingPadding(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // One item, so a switched-off streak (renders nothing) leaves no extra list spacing.
            item {
                // Tasks done first, then the streak (#12).
                Column {
                    TasksHeader(
                        state = state,
                        onAddClick = { showAddDialog = true },
                    )
                    header()
                }
            }

            if (state.userTasks.isEmpty()) {
                item { EmptyTasksCard() }
            } else {
                items(state.userTasks, key = { it.id }) { task ->
                    UserTaskCard(
                        task = task,
                        onMarkDone = { onMarkDone(task.id) },
                        onEdit = { taskBeingEdited = task },
                        onArchive = { onArchiveTask(task.id) },
                        onOpenOnMap = { onOpenOnMap(task.id) },
                    )
                }
            }

            if (suggestions.isNotEmpty()) {
                item { SuggestionsCard(suggestions, onAdd = onAddSuggestion) }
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

@Composable
private fun TasksHeader(
    state: MapUiState,
    onAddClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)) {
        Text(
            text = stringResource(R.string.tasks_eyebrow),
            color = NeonMagenta,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 3.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.tasks_title),
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = SheetBackground),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.tasks_add_button), fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = stringResource(R.string.tasks_completed_count, state.completedTaskCount, state.activeTaskCount),
            color = TextSecondary,
            fontSize = 15.sp,
        )
        Text(
            text = stringResource(R.string.tasks_im_here_hint),
            color = TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun UserTaskCard(
    task: UserTaskItem,
    onMarkDone: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onOpenOnMap: () -> Unit,
) {
    val accent = if (task.isCompleted) NeonGreen else NeonCyan
    val statusText = stringResource(if (task.isCompleted) R.string.tasks_status_completed else R.string.tasks_status_active)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SheetBackground)
            .border(1.dp, accent.copy(alpha = 0.35f), CardShape)
            .then(if (task.place != null) Modifier.clickable(onClick = onOpenOnMap) else Modifier)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = statusText,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .border(1.dp, accent, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.tasks_duration_min, task.durationMinutes),
                color = TextSecondary,
                fontSize = 13.sp,
            )
            IconButton(onClick = onArchive, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.tasks_delete_cd, task.title),
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Text(
            text = task.title,
            color = if (task.isCompleted) TextSecondary else Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )

        task.place?.let { place ->
            Text(place.name, color = TextSecondary, fontSize = 13.sp)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!task.isCompleted) {
                OutlinedButton(
                    onClick = onMarkDone,
                    border = BorderStroke(1.dp, NeonCyan),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(stringResource(R.string.tasks_mark_done), color = NeonCyan, fontSize = 13.sp)
                }
            }
            TextButton(onClick = onEdit) {
                Text(stringResource(R.string.tasks_edit), color = TextSecondary, fontSize = 13.sp)
            }
            if (task.place != null) {
                Text(
                    text = stringResource(R.string.tasks_view_on_map),
                    color = NeonMagenta,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable(onClick = onOpenOnMap),
                )
            }
        }
    }
}

@Composable
private fun SuggestionsCard(
    suggestions: List<Suggestion>,
    onAdd: (Suggestion) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .border(1.dp, NeonMagenta.copy(alpha = 0.35f), CardShape)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.tasks_suggestions_title),
            color = NeonMagenta,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 3.sp,
        )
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
            Text(suggestion.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = stringResource(R.string.tasks_suggestion_details, suggestion.durationMinutes, suggestion.description),
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }
        IconButton(onClick = onAdd) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.tasks_suggestion_add_cd, suggestion.title),
                tint = NeonCyan,
            )
        }
    }
}

@Composable
private fun EmptyTasksCard() {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TextSecondary.copy(alpha = 0.25f), CardShape)
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.tasks_empty_title), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(
            text = stringResource(R.string.tasks_empty_body),
            color = TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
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
        containerColor = SheetBackground,
        titleContentColor = Color.White,
        textContentColor = TextSecondary,
        title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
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
                Text(confirmLabel, color = if (canConfirm) NeonCyan else TextSecondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.add_pref_cancel), color = TextSecondary)
            }
        },
    )
}
