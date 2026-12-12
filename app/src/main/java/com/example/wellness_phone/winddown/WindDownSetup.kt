package com.example.wellness_phone.winddown

import android.content.Context
import com.example.wellness_phone.AppContainer
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.HourBucket
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.buildRiskGrid
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.headsup.DefaultTaggedApps
import com.example.wellness_phone.headsup.TaggedAppsSource
import java.time.Clock
import java.time.LocalDate

private const val GRID_DAYS = DetectionThresholds.GRID_WEEKS * 7L

fun createWindDownController(context: Context, container: AppContainer): WindDownController {
    val prefs = context.getSharedPreferences("wind_down", Context.MODE_PRIVATE)
    return WindDownController(
        clock = container.clock,
        nudgeSettings = container.nudgeSettings,
        settings = container.windDownSettings,
        riskyWindows = { learnedRiskyWindows(container.usageRepository, container.clock, DefaultTaggedApps) },
        memory = PrefsWindDownMemory(prefs),
        grayscale = SystemGrayscale(context),
        dnd = SystemDndRules(context, prefs),
        notice = WindDownNotifier(context),
    )
}

// Same grid as HeadsUpScheduler and DemoMode build.
private suspend fun learnedRiskyWindows(
    repository: UsageRepository,
    clock: Clock,
    taggedApps: TaggedAppsSource,
): List<RiskyWindow> {
    val today = LocalDate.now(clock)
    val tagged = taggedApps.tagged()
    val buckets = repository.hourlyUsageBetween(today.minusDays(GRID_DAYS), today.minusDays(1))
        .filter { it.packageName in tagged }
        .map { HourBucket(LocalDate.parse(it.date), it.hour, it.minutes) }
    val observedFrom = buckets.minOfOrNull { it.date } ?: today
    return topRiskyWindows(buildRiskGrid(buckets, observedFrom, today))
}
