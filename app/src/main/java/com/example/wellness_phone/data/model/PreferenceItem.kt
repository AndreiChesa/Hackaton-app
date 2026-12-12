package com.example.wellness_phone.data.model

data class PreferenceItem(
    val id: String,
    val name: String,
    val isEnabled: Boolean = false,
)

/** Starter interests shown on first launch, all initially disabled. */
object DefaultPreferences {
    val items: List<PreferenceItem> = listOf(
        PreferenceItem(id = "sport", name = "Sport"),
        PreferenceItem(id = "citit", name = "Citit"),
        PreferenceItem(id = "natura", name = "Natură"),
        PreferenceItem(id = "plimbare", name = "Plimbare"),
        PreferenceItem(id = "relaxare", name = "Relaxare"),
    )
}
