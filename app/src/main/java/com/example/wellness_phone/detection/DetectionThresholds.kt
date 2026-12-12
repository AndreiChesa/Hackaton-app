package com.example.wellness_phone.detection

import java.time.Duration

object DetectionThresholds {
    val RISKY_SESSION_DURATION: Duration = Duration.ofMinutes(20)

    // Gaps shorter than this (app switch or screen-off) keep a session going but do not count as time.
    val SWITCH_AWAY_TOLERANCE: Duration = Duration.ofMinutes(1)

    // The budget and the wind-down window reset at 04:00, not midnight, so late-night use stays one window.
    const val USAGE_DAY_START_HOUR = 4

    // Wind-down is an evening setting; a time from 04:00 up to this hour would cover the whole day, so it is ignored.
    const val EARLIEST_WIND_DOWN_HOUR = 12

    const val GRID_WEEKS = 4
    const val WEEKLY_DECAY = 0.5
    const val MIN_RISKY_MINUTES = 15.0
    const val MAX_RISKY_WINDOWS = 5
    val HEADS_UP_LEAD: Duration = Duration.ofMinutes(10)

    // "Pauză 6 minute" on the nudge screen: no nudges for this long.
    val NUDGE_BREAK: Duration = Duration.ofMinutes(6)

    // Issue #9: the pause screen shows on every open of a tagged app after at least this long away from it.
    val AWAY_BEFORE_NEW_OPEN: Duration = Duration.ofMinutes(1)

    // Issue #1: "Deschide oricum" becomes active after this countdown, longer when a risk reason is active.
    val OPEN_ANYWAY_COUNTDOWN: Duration = Duration.ofSeconds(5)
    val OPEN_ANYWAY_RISK_COUNTDOWN: Duration = Duration.ofSeconds(15)
}
