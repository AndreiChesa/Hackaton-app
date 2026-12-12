package com.example.wellness_phone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.ui.components.AddPreferenceChip
import com.example.wellness_phone.ui.components.AddPreferenceDialog
import com.example.wellness_phone.ui.components.PreferenceChip
import com.example.wellness_phone.ui.components.StatusRow
import com.example.wellness_phone.ui.profile.ProfileSubScreen
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.ui.theme.Spacing
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import com.example.wellness_phone.viewmodel.PreferencesUiState
import com.example.wellness_phone.viewmodel.PreferencesViewModel

// Opened from Profile. Leaving with unsaved edits asks to save or discard them first.
@Composable
fun PreferencesScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    backEnabled: Boolean = true,
    viewModel: PreferencesViewModel = viewModel(factory = PreferencesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var askingToLeave by rememberSaveable { mutableStateOf(false) }
    var closeAfterSave by rememberSaveable { mutableStateOf(false) }
    val requestClose = { if (state.hasUnsavedChanges) askingToLeave = true else onClose() }

    // A successful save returns to Profile, so the new interests are seen in use straight away.
    LaunchedEffect(state.showSavedConfirmation) {
        if (state.showSavedConfirmation) {
            viewModel.onSavedConfirmationHandled()
            onClose()
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            closeAfterSave = false
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(closeAfterSave, state.isSaving, state.hasUnsavedChanges) {
        if (closeAfterSave && !state.isSaving && !state.hasUnsavedChanges) onClose()
    }
    BackHandler(enabled = backEnabled, onBack = requestClose)

    ProfileSubScreen(
        title = stringResource(R.string.prefs_profile_title),
        onBack = requestClose,
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) {
        PreferencesContent(
            state = state,
            actions = PreferencesActions(
                onToggle = viewModel::onPreferenceToggled,
                onDelete = viewModel::onPreferenceDeleted,
                onAdd = viewModel::onAddPreferenceClicked,
                onSave = viewModel::onSaveChanges,
            ),
        )
    }

    state.addDialog?.let { dialog ->
        AddPreferenceDialog(
            state = dialog,
            onNameChange = viewModel::onNewPreferenceNameChanged,
            onConfirm = viewModel::onAddPreferenceConfirmed,
            onDismiss = viewModel::onAddPreferenceDismissed,
        )
    }
    if (askingToLeave) {
        UnsavedChangesDialog(
            onSave = { askingToLeave = false; closeAfterSave = true; viewModel.onSaveChanges() },
            onDiscard = { askingToLeave = false; viewModel.onDiscardChanges(); onClose() },
            onDismiss = { askingToLeave = false },
        )
    }
}

@Composable
private fun UnsavedChangesDialog(onSave: () -> Unit, onDiscard: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.prefs_leave_title)) },
        text = { Text(stringResource(R.string.prefs_leave_text)) },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.prefs_leave_save)) } },
        dismissButton = { TextButton(onClick = onDiscard) { Text(stringResource(R.string.prefs_leave_discard)) } },
    )
}

private class PreferencesActions(
    val onToggle: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onAdd: () -> Unit,
    val onSave: () -> Unit,
)

@Composable
private fun PreferencesContent(
    state: PreferencesUiState,
    actions: PreferencesActions,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.screen, vertical = Spacing.s),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            PreferencesHeader()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                state.items.forEach { item ->
                    PreferenceChip(
                        item = item,
                        enabled = state.canEdit,
                        onToggle = { actions.onToggle(item.id) },
                        onDelete = { actions.onDelete(item.id) },
                    )
                }
                AddPreferenceChip(enabled = state.canEdit, onClick = actions.onAdd)
            }
            EmptyNote(state)
        }
        SaveButton(state, actions.onSave)
        SaveStatus(state)
    }
}

// The title is in the top bar, so the screen opens with what to do.
@Composable
private fun PreferencesHeader() {
    Text(
        stringResource(R.string.prefs_profile_subtitle),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun SaveButton(state: PreferencesUiState, onSave: () -> Unit) {
    Button(
        onClick = onSave,
        enabled = state.canSave,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.m),
    ) {
        if (state.isSaving) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(stringResource(R.string.prefs_profile_primary))
        }
    }
}

// The chips show which interests are on, so only an empty or all-off list gets a line.
@Composable
private fun EmptyNote(state: PreferencesUiState) {
    val label = when {
        state.isLoading -> return
        state.items.isEmpty() -> stringResource(R.string.prefs_empty_list)
        state.enabledCount == 0 -> stringResource(R.string.prefs_none_active)
        else -> return
    }
    Text(text = label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun SaveStatus(state: PreferencesUiState) {
    // A polite live region, so a screen reader hears "Interests saved" without moving focus.
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        when {
            state.showSavedConfirmation -> StatusRow(
                icon = painterResource(R.drawable.ic_check_circle),
                text = stringResource(R.string.prefs_saved_confirmation),
                tint = ExtendedTheme.colors.success,
            )
            state.hasUnsavedChanges && !state.isLoading -> Text(
                stringResource(R.string.prefs_unsaved_changes),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private val PreviewActions = PreferencesActions({}, {}, {}, {})

@Preview(heightDp = 800)
@Composable
private fun PreferencesProfilePreview() {
    val items = listOf(
        PreferenceItem("1", "Sports", isEnabled = true),
        PreferenceItem("2", "Reading"),
        PreferenceItem("3", "Boxing", isEnabled = true),
    )
    WellnessphoneTheme {
        PreferencesContent(
            state = PreferencesUiState(
                isLoading = false,
                items = items,
                savedItems = items,
                showSavedConfirmation = true,
            ),
            actions = PreviewActions,
        )
    }
}
