package com.example.wellness_phone.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.util.MAX_PREFERENCE_NAME_LENGTH
import com.example.wellness_phone.util.PreferenceNameError
import com.example.wellness_phone.viewmodel.AddPreferenceDialogState

@Composable
fun AddPreferenceDialog(
    state: AddPreferenceDialogState,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val visibleError = when (state.error) {
        PreferenceNameError.DUPLICATE -> stringResource(R.string.add_pref_error_duplicate)
        PreferenceNameError.TOO_LONG -> stringResource(R.string.add_pref_error_too_long, MAX_PREFERENCE_NAME_LENGTH)
        PreferenceNameError.EMPTY, null -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_pref_title)) },
        text = {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                singleLine = true,
                label = { Text(stringResource(R.string.add_pref_label)) },
                placeholder = { Text(stringResource(R.string.add_pref_placeholder)) },
                isError = visibleError != null,
                supportingText = {
                    Text(visibleError ?: "${state.name.length}/$MAX_PREFERENCE_NAME_LENGTH")
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onConfirm() }),
                shape = RoundedCornerShape(14.dp),
                // A name that cannot be added is not a failure, so its hint is neutral rather than red.
                colors = OutlinedTextFieldDefaults.colors(
                    errorBorderColor = MaterialTheme.colorScheme.onSurface,
                    errorSupportingTextColor = MaterialTheme.colorScheme.onSurface,
                    errorLabelColor = MaterialTheme.colorScheme.onSurface,
                    errorCursorColor = MaterialTheme.colorScheme.primary,
                    errorTrailingIconColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = state.canConfirm) {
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
