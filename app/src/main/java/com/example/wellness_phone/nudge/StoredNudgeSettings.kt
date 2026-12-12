package com.example.wellness_phone.nudge

import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.StreakRepository
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalTime

// Until onboarding (#5) fills them in, missing values fall back to the stand-in defaults.
class StoredNudgeSettings(
    private val settings: SettingsRepository,
    private val streak: StreakRepository,
) : NudgeSettingsSource {
    override suspend fun current(): NudgeSettings {
        val defaults = DefaultNudgeSettings.current()
        val stored = settings.settings()
        return NudgeSettings(
            enabled = stored.nudgesEnabled,
            taggedApps = taggedPackagesOrDefaults(settings),
            windDown = stored.windDownTime?.let(::parseWindDownOrNull) ?: defaults.windDown,
            dailyBudget = stored.dailyBudgetMinutes?.let { Duration.ofMinutes(it.toLong()) } ?: defaults.dailyBudget,
            ifThenPlan = streak.latestIfThenPlan(),
        )
    }
}

// One list for the pause screen, heads-up, wind-down and demo mode: the tagged_apps table, the defaults while it is empty.
suspend fun taggedPackagesOrDefaults(settings: SettingsRepository): Set<String> =
    settings.observeTaggedApps().first().map { it.packageName }.toSet().ifEmpty { DEFAULT_TAGGED_APP_NAMES.keys }

// Runs inside the monitor loop, so a malformed stored time falls back instead of throwing.
private fun parseWindDownOrNull(text: String): LocalTime? = runCatching { LocalTime.parse(text) }.getOrNull()
