package com.example.wellness_phone.data.model

import kotlinx.serialization.Serializable

/** O preferință a utilizatorului (ex: „Sport”), care poate fi activată, dezactivată sau ștearsă. */
@Serializable
data class PreferenceItem(
    val id: String,
    val name: String,
    val isEnabled: Boolean = false,
)

/** Lista cu care pornește onboarding-ul: câteva preferințe predefinite, toate dezactivate. */
object DefaultPreferences {
    val items: List<PreferenceItem> = listOf(
        PreferenceItem(id = "sport", name = "Sport"),
        PreferenceItem(id = "citit", name = "Citit"),
        PreferenceItem(id = "natura", name = "Natură"),
        PreferenceItem(id = "plimbare", name = "Plimbare"),
        PreferenceItem(id = "relaxare", name = "Relaxare"),
    )
}
