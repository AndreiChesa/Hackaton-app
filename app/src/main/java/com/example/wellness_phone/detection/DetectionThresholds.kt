package com.example.wellness_phone.detection

import java.time.Duration

object DetectionThresholds {
    val RISKY_SESSION_DURATION: Duration = Duration.ofMinutes(20)

    // Gaps shorter than this (app switch or screen-off) keep a session going but do not count as time.
    val SWITCH_AWAY_TOLERANCE: Duration = Duration.ofMinutes(1)

    // The budget and the wind-down window reset at 04:00, not midnight, so late-night use stays one window.
    const val USAGE_DAY_START_HOUR = 4

    const val GRID_WEEKS = 4
    const val WEEKLY_DECAY = 0.5
    const val MIN_RISKY_MINUTES = 15.0
    const val MAX_RISKY_WINDOWS = 5
    val HEADS_UP_LEAD: Duration = Duration.ofMinutes(10)
}
