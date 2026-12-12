package com.example.wellness_phone.nudge

import com.example.wellness_phone.data.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalTime

// Until onboarding (#5) fills them in, missing values fall back to the stand-in defaults.
class StoredNudgeSettings(private val settings: SettingsRepository) : NudgeSettingsSource {
    override suspend fun current(): NudgeSettings {
        val defaults = DefaultNudgeSettings.current()
        val stored = settings.settings()
        val tagged = settings.observeTaggedApps().first().map { it.packageName }.toSet()
        return NudgeSettings(
            enabled = stored.nudgesEnabled,
            taggedApps = tagged.ifEmpty { defaults.taggedApps },
            windDown = stored.windDownTime?.let(::parseWindDownOrNull) ?: defaults.windDown,
            dailyBudget = stored.dailyBudgetMinutes?.let { Duration.ofMinutes(it.toLong()) } ?: defaults.dailyBudget,
        )
    }
}

// Runs inside the monitor loop, so a malformed stored time falls back instead of throwing.
private fun parseWindDownOrNull(text: String): LocalTime? = runCatching { LocalTime.parse(text) }.getOrNull()
