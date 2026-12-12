package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.util.PreferenceNameError

data class AddPreferenceDialogState(
    val name: String = "",
    val error: PreferenceNameError? = PreferenceNameError.EMPTY,
) {
    val canConfirm: Boolean get() = error == null
}

data class PreferencesUiState(
    val items: List<PreferenceItem> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val savedItems: List<PreferenceItem>? = null,
    val addDialog: AddPreferenceDialogState? = null,
    val showSavedConfirmation: Boolean = false,
    val message: String? = null,
) {
    val enabledCount: Int
        get() = items.count { it.isEnabled }

    val hasUnsavedChanges: Boolean
        get() = savedItems != null && items != savedItems

    val canEdit: Boolean
        get() = !isLoading && !isSaving

    val canSave: Boolean
        get() = canEdit && hasUnsavedChanges && enabledCount > 0
}
