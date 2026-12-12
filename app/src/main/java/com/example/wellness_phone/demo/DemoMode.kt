package com.example.wellness_phone.demo

import android.content.SharedPreferences
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.HourBucket
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.buildRiskGrid
import com.example.wellness_phone.detection.nextStart
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.headsup.TaggedAppsSource
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

private const val KEY_SEEDED_FOR = "seeded_for_date"
private const val KEY_SEEDED_PACKAGES = "seeded_packages"
private const val GRID_DAYS = DetectionThresholds.GRID_WEEKS * 7L

// Lands just inside the window, so "in a risky window" checks see it.
private val INTO_WINDOW_OFFSET: Duration = Duration.ofMinutes(1)

/**
 * Seeded history and time travel for the stage demo (#20). The preferences remember which day was seeded,
 * so clearing removes exactly those minutes and rows even after a restart.
 */
class DemoMode(
    private val prefs: SharedPreferences,
    private val repository: UsageRepository,
    private val clock: MovableClock,
    private val taggedApps: TaggedAppsSource,
    private val taskSeeder: DemoTaskSeeder,
) {
    private val demoDataLoaded = MutableStateFlow(prefs.contains(KEY_SEEDED_FOR))
    private val timeTravelling = MutableStateFlow(false)

    val isDemoDataLoaded: StateFlow<Boolean> = demoDataLoaded.asStateFlow()

    // While true the live monitor is paused: system event times are real, mixing them with a moved clock drifts (#20).
    val isTimeTravelling: StateFlow<Boolean> = timeTravelling.asStateFlow()

    suspend fun loadDemoData() {
        if (prefs.contains(KEY_SEEDED_FOR)) return
        val today = LocalDate.now(clock)
        val packages = taggedApps.tagged()
        repository.recordPoll(emptyList(), demoHourlyUsage(today, packages.toList()))
        taskSeeder.seed()
        prefs.edit().putString(KEY_SEEDED_FOR, today.toString()).putStringSet(KEY_SEEDED_PACKAGES, packages).apply()
        demoDataLoaded.value = true
    }

    suspend fun clearDemoData() {
        val seededFor = prefs.getString(KEY_SEEDED_FOR, null) ?: return
        val packages = prefs.getStringSet(KEY_SEEDED_PACKAGES, emptySet()).orEmpty().toList()
        repository.subtractMinutes(demoHourlyUsage(LocalDate.parse(seededFor), packages))
        taskSeeder.clear()
        prefs.edit().remove(KEY_SEEDED_FOR).remove(KEY_SEEDED_PACKAGES).apply()
        demoDataLoaded.value = false
    }

    // The flag goes up before the clock moves, so the monitor never polls with a moved clock.
    fun moveClockBy(duration: Duration) {
        timeTravelling.value = true
        clock.offset = clock.offset.plus(duration)
    }

    /** False if there is no risky window to jump to. */
    suspend fun jumpBeforeNextRiskyWindow(): Boolean =
        jumpTo { it.minus(DetectionThresholds.HEADS_UP_LEAD) }

    suspend fun jumpIntoNextRiskyWindow(): Boolean =
        jumpTo { it.plus(INTO_WINDOW_OFFSET) }

    // The clock is reset before the flag goes down, so the monitor resumes on real time.
    fun backToRealTime() {
        clock.reset()
        timeTravelling.value = false
    }

    private suspend fun jumpTo(fromWindowStart: (Instant) -> Instant): Boolean {
        val now = clock.instant()
        val nextStart = riskyWindows().minOfOrNull { it.nextStart(now, clock.zone) } ?: return false
        timeTravelling.value = true
        clock.setTo(fromWindowStart(nextStart))
        return true
    }

    // Same grid as the heads-up scheduler builds.
    private suspend fun riskyWindows(): List<RiskyWindow> {
        val today = LocalDate.now(clock)
        val tagged = taggedApps.tagged()
        val buckets = repository.hourlyUsageBetween(today.minusDays(GRID_DAYS), today.minusDays(1))
            .filter { it.packageName in tagged }
            .map { HourBucket(LocalDate.parse(it.date), it.hour, it.minutes) }
        val observedFrom = buckets.minOfOrNull { it.date } ?: today
        return topRiskyWindows(buildRiskGrid(buckets, observedFrom, today))
    }
}
