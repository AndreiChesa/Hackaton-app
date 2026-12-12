package com.example.wellness_phone.data

import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.HourBucket
import com.example.wellness_phone.detection.RiskGrid
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.buildRiskGrid
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.nudge.taggedPackagesOrDefaults
import java.time.Clock
import java.time.LocalDate

private const val GRID_DAYS = DetectionThresholds.GRID_WEEKS * 7L

// The one risk grid the heads-up, the risky-hour gray screen, demo mode and Profile share: the last 28 full days of the tagged apps.
class LearnedRiskyWindows(
    private val usage: UsageRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    suspend fun current(): List<RiskyWindow> = topRiskyWindows(grid())

    // Profile (#18) shows the grid itself as a heat grid.
    suspend fun grid(): RiskGrid = learnedRiskGrid(usage, taggedPackagesOrDefaults(settings), LocalDate.now(clock))
}

// The pause screen builds its windows here too, so it never disagrees with the grid the rest of the app shows.
// Days count as observed from the first recorded hour of a chosen app.
suspend fun learnedRiskGrid(usage: UsageRepository, tagged: Set<String>, today: LocalDate): RiskGrid {
    val buckets = usage.hourlyUsageBetween(today.minusDays(GRID_DAYS), today.minusDays(1))
        .filter { it.packageName in tagged }
        .map { HourBucket(LocalDate.parse(it.date), it.hour, it.minutes) }
    val observedFrom = buckets.minOfOrNull { it.date } ?: today
    return buildRiskGrid(buckets, observedFrom, today)
}
