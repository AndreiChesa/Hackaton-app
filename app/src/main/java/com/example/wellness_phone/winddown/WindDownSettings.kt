package com.example.wellness_phone.winddown

data class WindDownSettings(
    val windDownEnabled: Boolean,
    val riskyGrayscaleEnabled: Boolean,
)

// Replaced by settings.wind_down_enabled and settings.risky_grayscale_enabled (#4) and the Profile switches (#5).
interface WindDownSettingsSource {
    suspend fun current(): WindDownSettings
}

object DefaultWindDownSettings : WindDownSettingsSource {
    override suspend fun current() = WindDownSettings(windDownEnabled = true, riskyGrayscaleEnabled = true)
}
