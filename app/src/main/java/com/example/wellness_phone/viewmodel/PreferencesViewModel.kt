package com.example.wellness_phone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.data.repository.PreferencesRepository
import com.example.wellness_phone.util.MAX_PREFERENCE_NAME_LENGTH
import com.example.wellness_phone.util.cleanPreferenceName
import com.example.wellness_phone.util.validatePreferenceName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Manages the user's interest list (toggle, add without duplicates, delete).
 * Edits stay local until Continue (onboarding) or Save changes (Profile).
 */
class PreferencesViewModel(
    private val repository: PreferencesRepository,
    mode: PreferencesMode = PreferencesMode.ONBOARDING,
    private val newId: () -> String = { "custom-${UUID.randomUUID()}" },
) : ViewModel() {

    private val _uiState = MutableStateFlow(PreferencesUiState(mode = mode))
    val uiState: StateFlow<PreferencesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observePreferences()
                .catch { emit(null) }
                .collect { existing ->
                    _uiState.update { current ->
                        val shouldSyncItems = current.isLoading || !current.hasUnsavedChanges
                        current.copy(
                            isLoading = false,
                            savedItems = existing,
                            items = if (shouldSyncItems) existing ?: DefaultPreferences.items else current.items,
                        )
                    }
                }
        }
    }

    fun onPreferenceToggled(id: String) = editItems { items ->
        items.map { if (it.id == id) it.copy(isEnabled = !it.isEnabled) else it }
    }

    fun onPreferenceDeleted(id: String) = editItems { items ->
        items.filterNot { it.id == id }
    }

    fun onAddPreferenceClicked() {
        if (!_uiState.value.canEdit) return
        _uiState.update { it.copy(addDialog = AddPreferenceDialogState()) }
    }

    fun onNewPreferenceNameChanged(name: String) {
        _uiState.update { state ->
            val dialog = state.addDialog ?: return@update state
            val limited = name.take(MAX_PREFERENCE_NAME_LENGTH)
            state.copy(addDialog = dialog.copy(name = limited, error = validatePreferenceName(limited, state.items.map { it.name })))
        }
    }

    fun onAddPreferenceConfirmed() {
        val state = _uiState.value
        val dialog = state.addDialog ?: return
        val error = validatePreferenceName(dialog.name, state.items.map { it.name })
        if (error != null) {
            _uiState.update { it.copy(addDialog = dialog.copy(error = error)) }
            return
        }
        val item = PreferenceItem(id = newId(), name = cleanPreferenceName(dialog.name), isEnabled = true)
        _uiState.update { it.copy(items = it.items + item, addDialog = null, showSavedConfirmation = false) }
    }

    fun onAddPreferenceDismissed() {
        _uiState.update { it.copy(addDialog = null) }
    }

    fun onContinue() {
        val state = _uiState.value
        if (state.mode != PreferencesMode.ONBOARDING || !state.canContinue) return
        save(state.items)
    }

    /** Saves the default list (none enabled) so onboarding does not reappear on next launch. */
    fun onSkip() {
        val state = _uiState.value
        if (state.mode != PreferencesMode.ONBOARDING || !state.canEdit) return
        save(DefaultPreferences.items)
    }

    fun onSaveChanges() {
        val state = _uiState.value
        if (state.mode != PreferencesMode.PROFILE || !state.canSave) return
        save(state.items)
    }

    fun onDoneHandled() {
        _uiState.update { it.copy(isDone = false) }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun editItems(transform: (List<PreferenceItem>) -> List<PreferenceItem>) {
        if (!_uiState.value.canEdit) return
        _uiState.update { it.copy(items = transform(it.items), showSavedConfirmation = false) }
    }

    private fun save(items: List<PreferenceItem>) {
        _uiState.update { it.copy(isSaving = true, showSavedConfirmation = false) }
        viewModelScope.launch {
            repository.savePreferences(items)
                .onSuccess {
                    _uiState.update {
                        val isProfile = it.mode == PreferencesMode.PROFILE
                        it.copy(
                            isSaving = false,
                            items = items,
                            savedItems = items,
                            isDone = !isProfile,
                            showSavedConfirmation = isProfile,
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(isSaving = false, message = "Nu am putut salva interesele. Încearcă din nou.")
                    }
                }
        }
    }

    companion object {
        fun factory(mode: PreferencesMode): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PreferencesViewModel(checkNotNull(this[APPLICATION_KEY]).appContainer.preferencesRepository, mode)
            }
        }
    }
}
