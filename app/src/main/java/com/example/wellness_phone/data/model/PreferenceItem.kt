package com.example.wellness_phone.data.model

data class PreferenceItem(
    val id: String,
    val name: String,
    val isEnabled: Boolean = false,
)

/** Starter interests shown on first launch, all initially disabled. */
object DefaultPreferences {
    val items: List<PreferenceItem> = listOf(
        PreferenceItem(id = "sport", name = "Sports"),
        PreferenceItem(id = "reading", name = "Reading"),
        PreferenceItem(id = "nature", name = "Nature"),
        PreferenceItem(id = "walking", name = "Walking"),
        PreferenceItem(id = "relaxation", name = "Relaxation"),
    )
}
