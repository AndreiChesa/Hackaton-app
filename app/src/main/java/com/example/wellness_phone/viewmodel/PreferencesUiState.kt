package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.DefaultPreferences
import com.example.wellness_phone.data.model.PreferenceItem
import com.example.wellness_phone.util.PreferenceNameError

/** ONBOARDING: prima pornire, cu „Continuă” / „Sari peste”. PROFILE: tab-ul Profil, cu „Salvează modificările”. */
enum class PreferencesMode { ONBOARDING, PROFILE }

/** Dialogul „Adaugă preferință”. [error] e `null` când numele poate fi adăugat. */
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
    /** Ultima listă salvată (`null` = nimic salvat încă); folosită ca să știm dacă există modificări nesalvate. */
    val savedItems: List<PreferenceItem>? = null,
    /** Deschis doar cât timp utilizatorul adaugă o preferință nouă. */
    val addDialog: AddPreferenceDialogState? = null,
    /** Doar ONBOARDING. Eveniment unic: preferințele au fost salvate / sărite, se poate naviga. */
    val isDone: Boolean = false,
    /** Doar PROFILE. Confirmarea „salvat”, ascunsă la următoarea modificare. */
    val showSavedConfirmation: Boolean = false,
    val message: String? = null,
) {
    val enabledCount: Int
        get() = items.count { it.isEnabled }

    val hasUnsavedChanges: Boolean
        get() = items != (savedItems ?: DefaultPreferences.items)

    /** Lista poate fi modificată (nu se încarcă și nu se salvează chiar acum). */
    val canEdit: Boolean
        get() = !isLoading && !isSaving

    /** Onboarding: activ dacă e activată cel puțin o preferință. */
    val canContinue: Boolean
        get() = canEdit && enabledCount > 0

    /** Profil: activ doar când există modificări față de ce e salvat. */
    val canSave: Boolean
        get() = canEdit && hasUnsavedChanges
}
