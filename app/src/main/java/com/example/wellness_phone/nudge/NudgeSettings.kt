package com.example.wellness_phone.nudge

import java.time.Duration
import java.time.LocalTime

data class NudgeSettings(
    val enabled: Boolean,
    val taggedApps: Set<String>,
    val windDown: LocalTime,
    val dailyBudget: Duration,
    // The if-then plan from the weekly review (#18), shown on the pause screen.
    val ifThenPlan: String? = null,
)

// StoredNudgeSettings reads the database; DefaultNudgeSettings holds the fallbacks for values not set yet.
interface NudgeSettingsSource {
    suspend fun current(): NudgeSettings
}

val DEFAULT_TAGGED_APP_NAMES: Map<String, String> = mapOf(
    "com.zhiliaoapp.musically" to "TikTok",
    "com.instagram.android" to "Instagram",
    "com.google.android.youtube" to "YouTube",
    "com.facebook.katana" to "Facebook",
    "com.reddit.frontpage" to "Reddit",
)

object DefaultNudgeSettings : NudgeSettingsSource {
    override suspend fun current() = NudgeSettings(
        enabled = true,
        taggedApps = DEFAULT_TAGGED_APP_NAMES.keys,
        windDown = LocalTime.of(22, 30),
        dailyBudget = Duration.ofMinutes(60),
    )
}
