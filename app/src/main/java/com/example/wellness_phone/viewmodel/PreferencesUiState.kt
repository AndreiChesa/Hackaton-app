package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.util.PreferenceNameError

enum class PreferencesMode { ONBOARDING, PROFILE }

data class AddPreferenceDialogState(
    val name: String = "",
    val error: PreferenceNameError? = PreferenceNameError.EMPTY,
) {
    val canConfirm: Boolean get() = error == null
}

data class PreferencesUiState(
    val mode: PreferencesMode = PreferencesMode.ONBOARDING,
    val items: List<PreferenceItem> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val savedItems: List<PreferenceItem>? = null,
    val addDialog: AddPreferenceDialogState? = null,
    val isDone: Boolean = false,
    val showSavedConfirmation: Boolean = false,
    val message: String? = null,
) {
    val enabledCount: Int
        get() = items.count { it.isEnabled }

    val hasUnsavedChanges: Boolean
        get() = items != (savedItems ?: DefaultPreferences.items)

    val canEdit: Boolean
        get() = !isLoading && !isSaving

    val canContinue: Boolean
        get() = canEdit && enabledCount > 0

    val canSave: Boolean
        get() = canEdit && hasUnsavedChanges
}
