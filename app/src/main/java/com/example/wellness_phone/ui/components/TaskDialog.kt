package com.example.wellness_phone.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.theme.Spacing

private const val DEFAULT_TASK_MINUTES = 15

/** Add or edit a task: a title and a duration in minutes. Used by Tasks and by a long-press on the Map. */
@Composable
fun TaskDialog(
    dialogTitle: String,
    confirmLabel: String,
    onConfirm: (title: String, durationMinutes: Int) -> Unit,
    onDismiss: () -> Unit,
    initialTitle: String = "",
    initialDurationMinutes: Int = DEFAULT_TASK_MINUTES,
) {
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var durationText by rememberSaveable { mutableStateOf(initialDurationMinutes.toString()) }
    val duration = durationText.toIntOrNull()
    val canConfirm = title.trim().isNotEmpty() && duration != null && duration > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.task_dialog_title_label)) },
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
