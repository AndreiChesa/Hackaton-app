package com.example.wellness_phone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import com.example.wellness_phone.viewmodel.PreferencesUiState
import com.example.wellness_phone.viewmodel.PreferencesViewModel

@Composable
fun PreferencesScreen(
    onSaved: () -> Unit = {},
    viewModel: PreferencesViewModel = viewModel(factory = PreferencesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.showSavedConfirmation) {
        if (state.showSavedConfirmation) {
            viewModel.onSavedConfirmationHandled()
            onSaved()
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        PreferencesContent(
            state = state,
            actions = PreferencesActions(
                onToggle = viewModel::onPreferenceToggled,
                onDelete = viewModel::onPreferenceDeleted,
                onAdd = viewModel::onAddPreferenceClicked,
                onSave = viewModel::onSaveChanges,
            ),
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 140.dp),
        ) { data ->
            Snackbar(snackbarData = data)
        }
    }

    state.addDialog?.let { dialog ->
        AddPreferenceDialog(
            state = dialog,
            onNameChange = viewModel::onNewPreferenceNameChanged,
            onConfirm = viewModel::onAddPreferenceConfirmed,
            onDismiss = viewModel::onAddPreferenceDismissed,
        )
    }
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
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PreferencesHeader()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
            ActiveCountLabel(state)
        }
        SaveButton(state, actions.onSave)
        SaveStatus(state)
    }
}

@Composable
private fun PreferencesHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        Text(stringResource(R.string.prefs_profile_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.prefs_profile_subtitle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun SaveButton(state: PreferencesUiState, onSave: () -> Unit) {
    Button(
        onClick = onSave,
        enabled = state.canSave,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .height(54.dp),
    ) {
        if (state.isSaving) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(stringResource(R.string.prefs_profile_primary))
        }
    }
}

@Composable
private fun ActiveCountLabel(state: PreferencesUiState) {
    val label = when {
        state.isLoading -> ""
        state.items.isEmpty() -> stringResource(R.string.prefs_empty_list)
        state.enabledCount == 0 -> stringResource(R.string.prefs_none_active)
        state.enabledCount == 1 -> stringResource(R.string.prefs_one_active)
        else -> stringResource(R.string.prefs_many_active, state.enabledCount)
    }
    Text(text = label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun SaveStatus(state: PreferencesUiState) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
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
                style = MaterialTheme.typography.labelLarge,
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
