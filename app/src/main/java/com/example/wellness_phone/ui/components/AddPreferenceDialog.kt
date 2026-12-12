package com.example.wellness_phone.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary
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
        containerColor = SheetBackground,
        titleContentColor = Color.White,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(24.dp),
        title = { Text(stringResource(R.string.add_pref_title), fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                singleLine = true,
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
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = SheetBackground,
                    unfocusedContainerColor = SheetBackground,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = TextSecondary.copy(alpha = 0.35f),
                    focusedPlaceholderColor = TextSecondary.copy(alpha = 0.6f),
                    unfocusedPlaceholderColor = TextSecondary.copy(alpha = 0.6f),
                    focusedSupportingTextColor = TextSecondary,
                    unfocusedSupportingTextColor = TextSecondary,
                    errorBorderColor = NeonMagenta,
                    errorSupportingTextColor = NeonMagenta,
                    errorContainerColor = SheetBackground,
                    errorTextColor = Color.White,
                    errorCursorColor = NeonMagenta,
                    cursorColor = NeonCyan,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = state.canConfirm) {
                Text(
                    text = stringResource(R.string.add_pref_confirm),
                    color = if (state.canConfirm) NeonCyan else TextSecondary.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.add_pref_cancel), color = TextSecondary)
            }
        },
    )
}
