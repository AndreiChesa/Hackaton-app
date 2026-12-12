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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.ui.components.AddPreferenceChip
import com.example.wellness_phone.ui.components.AddPreferenceDialog
import com.example.wellness_phone.ui.components.PreferenceChip
import com.example.wellness_phone.ui.theme.MapBackground
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonGreen
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary
import com.example.wellness_phone.viewmodel.PreferencesMode
import com.example.wellness_phone.viewmodel.PreferencesUiState
import com.example.wellness_phone.viewmodel.PreferencesViewModel

/**
 * Ecranul de preferințe (listă dinamică: activare, adăugare, ștergere), în două moduri:
 * - ONBOARDING: prima pornire, cu „Continuă spre hartă” / „Sari peste”; [onDone] navighează mai departe.
 * - PROFILE: tab-ul Profil, cu „Salvează modificările” și confirmare; rămâne pe loc.
 */
@Composable
fun PreferencesScreen(
    mode: PreferencesMode,
    onDone: () -> Unit = {},
    viewModel: PreferencesViewModel = viewModel(
        key = "preferences-${mode.name}",
        factory = PreferencesViewModel.factory(mode),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            viewModel.onDoneHandled()
            onDone()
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
                onPrimary = if (mode == PreferencesMode.ONBOARDING) viewModel::onContinue else viewModel::onSaveChanges,
                onSkip = viewModel::onSkip,
            ),
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 140.dp),
        ) { data ->
            Snackbar(snackbarData = data, containerColor = SheetBackground, contentColor = Color.White)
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

/** Evenimentele ecranului, grupate ca să nu treacă prin 5 parametri separați. */
private class PreferencesActions(
    val onToggle: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onAdd: () -> Unit,
    val onPrimary: () -> Unit,
    val onSkip: () -> Unit,
)

private data class PreferencesTexts(val eyebrow: String, val title: String, val subtitle: String, val primary: String)

private val PreferencesMode.texts: PreferencesTexts
    get() = when (this) {
        PreferencesMode.ONBOARDING -> PreferencesTexts(
            eyebrow = "WELLNESS QUESTS",
            title = "Ce ai chef să faci azi în Cluj?",
            subtitle = "Activează ce ți se potrivește sau adaugă ceva nou. Le poți schimba oricând din tab-ul Profil.",
            primary = "Continuă spre hartă",
        )
        PreferencesMode.PROFILE -> PreferencesTexts(
            eyebrow = "PROFIL",
            title = "Preferințele tale",
            subtitle = "Atinge o preferință ca s-o activezi, × ca s-o ștergi. Nu ai nevoie de cont: totul rămâne pe telefon.",
            primary = "Salvează modificările",
        )
    }

@Composable
private fun PreferencesContent(state: PreferencesUiState, actions: PreferencesActions) {
    val texts = state.mode.texts
    val isOnboarding = state.mode == PreferencesMode.ONBOARDING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MapBackground)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = texts.eyebrow,
                color = NeonMagenta,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp,
                modifier = Modifier.padding(top = if (isOnboarding) 24.dp else 8.dp),
            )
            Text(texts.title, color = Color.White, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold)
            Text(texts.subtitle, color = TextSecondary, fontSize = 15.sp, lineHeight = 22.sp)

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

            Text(
                text = when {
                    state.isLoading -> ""
                    state.items.isEmpty() -> "Nu ai nicio preferință. Adaugă una nouă."
                    state.enabledCount == 0 -> "Nicio preferință activă."
                    state.enabledCount == 1 -> "1 preferință activă."
                    else -> "${state.enabledCount} preferințe active."
                },
                color = TextSecondary.copy(alpha = 0.8f),
                fontSize = 14.sp,
            )
        }

        Button(
            onClick = actions.onPrimary,
            enabled = if (isOnboarding) state.canContinue else state.canSave,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan,
                contentColor = SheetBackground,
                disabledContainerColor = SheetBackground,
                disabledContentColor = TextSecondary.copy(alpha = 0.6f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .height(54.dp),
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(color = SheetBackground, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            } else {
                Text(texts.primary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        if (isOnboarding) {
            TextButton(
                onClick = actions.onSkip,
                enabled = state.canEdit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                Text("Sari peste", color = TextSecondary)
            }
        } else {
            SaveStatus(state)
        }
    }
}

/** Sub butonul „Salvează”: confirmarea după salvare sau avertismentul de modificări nesalvate. */
@Composable
private fun SaveStatus(state: PreferencesUiState) {
    val (text, color) = when {
        state.showSavedConfirmation -> "✓  Preferințele au fost salvate" to NeonGreen
        state.hasUnsavedChanges && !state.isLoading -> "Ai modificări nesalvate" to TextSecondary
        else -> "" to TextSecondary
    }
    // Înălțime fixă, ca butonul să nu „sară” când apare sau dispare mesajul.
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
    ) {
        Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

private val PreviewActions = PreferencesActions({}, {}, {}, {}, {})

@Preview(showBackground = true, backgroundColor = 0xFF0A0A12, heightDp = 800)
@Composable
private fun PreferencesOnboardingPreview() {
    PreferencesContent(
        state = PreferencesUiState(
            isLoading = false,
            items = DefaultPreferences.items.map { if (it.id == "sport") it.copy(isEnabled = true) else it },
        ),
        actions = PreviewActions,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A12, heightDp = 800)
@Composable
private fun PreferencesProfilePreview() {
    val items = DefaultPreferences.items + PreferenceItem("custom-box", "Box", isEnabled = true)
    PreferencesContent(
        state = PreferencesUiState(
            mode = PreferencesMode.PROFILE,
            isLoading = false,
            items = items,
            savedItems = items,
            showSavedConfirmation = true,
        ),
        actions = PreviewActions,
    )
}
