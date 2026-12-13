package com.example.wellness_phone.detection

import java.time.Duration
import java.time.LocalTime

object DetectionThresholds {
    // Issue #1: the long-session pause comes after this much use since the last "Open anyway" (or since the session began).
    val RISKY_SESSION_DURATION: Duration = Duration.ofMinutes(15)

    // Gaps shorter than this (app switch or screen-off) keep a session going but do not count as time.
    val SWITCH_AWAY_TOLERANCE: Duration = Duration.ofMinutes(1)

    // The budget and the wind-down window reset at 04:00, not midnight, so late-night use stays one window.
    const val USAGE_DAY_START_HOUR = 4

    // Wind-down is an evening setting; a time from 04:00 up to this hour would cover the whole day, so it is ignored.
    const val EARLIEST_WIND_DOWN_HOUR = 12

    // Onboarding asks for a bedtime (20:00 to 03:59); wind-down starts this long before it.
    const val EARLIEST_BEDTIME_HOUR = 20
    val WIND_DOWN_LEAD: Duration = Duration.ofMinutes(60)
    // The home screen shows the dusk header in this stretch before wind-down starts.
    val DUSK_HOUR_LEAD: Duration = Duration.ofMinutes(60)
    val BEDTIME_CHOICE_STEP: Duration = Duration.ofMinutes(15)
    val DEFAULT_BEDTIME: LocalTime = LocalTime.of(23, 30)

    // Starting daily budget for tagged apps, chosen by the user in onboarding (#5).
    const val DEFAULT_DAILY_BUDGET_MINUTES = 120
    const val MIN_DAILY_BUDGET_MINUTES = 30
    const val MAX_DAILY_BUDGET_MINUTES = 240
    const val DAILY_BUDGET_STEP_MINUTES = 15

    // Durations offered for the user's own tasks in onboarding (#5).
    val TASK_DURATION_CHOICES_MINUTES = listOf(10, 20, 30, 60)

    const val GRID_WEEKS = 4
    const val WEEKLY_DECAY = 0.5
    const val MIN_RISKY_MINUTES = 15.0
    const val MAX_RISKY_WINDOWS = 5
    val HEADS_UP_LEAD: Duration = Duration.ofMinutes(10)

    // Issue #9: the pause screen shows on every open of a tagged app after at least this long away from it.
    val AWAY_BEFORE_NEW_OPEN: Duration = Duration.ofMinutes(1)
    // After "Close app" the closed app can still be reported in front for about one poll; a reopen after this pauses again.
    val CLOSING_GRACE: Duration = Duration.ofSeconds(2)

    // Issue #1: "Open anyway" becomes active after this countdown, the same whatever the reason for the pause.
    // Matches the 10-second friction delay validated in Grüning et al. (PNAS 2023).
    val OPEN_ANYWAY_COUNTDOWN: Duration = Duration.ofSeconds(10)
}
