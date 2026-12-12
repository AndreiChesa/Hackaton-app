package com.example.wellness_phone.winddown

import com.example.wellness_phone.data.SettingsRepository

data class WindDownSettings(
    val windDownEnabled: Boolean,
    val riskyGrayscaleEnabled: Boolean,
)

// A fun interface so the controller tests can pass plain values.
fun interface WindDownSettingsSource {
    suspend fun current(): WindDownSettings
}

class StoredWindDownSettings(private val settings: SettingsRepository) : WindDownSettingsSource {
    override suspend fun current(): WindDownSettings {
        val stored = settings.settings()
        return WindDownSettings(windDownEnabled = stored.windDownEnabled, riskyGrayscaleEnabled = stored.riskyGrayscaleEnabled)
    }
}
