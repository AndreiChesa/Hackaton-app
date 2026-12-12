package com.example.wellness_phone.demo

import android.content.SharedPreferences
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.UsageHistoryChanges
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.nextStart
import com.example.wellness_phone.nudge.taggedPackagesOrDefaults
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

private const val KEY_SEEDED_FOR = "seeded_for_date"
private const val KEY_SEEDED_PACKAGES = "seeded_packages"

// Lands just inside the window, so "in a risky window" checks see it.
private val INTO_WINDOW_OFFSET: Duration = Duration.ofMinutes(1)

/**
 * Seeded history and time travel for the stage demo (#20). The preferences remember which day was seeded,
 * so clearing removes exactly those minutes and rows even after a restart.
 */
class DemoMode(
    private val prefs: SharedPreferences,
    private val repository: UsageRepository,
    private val settings: SettingsRepository,
    private val riskyWindows: LearnedRiskyWindows,
    private val clock: MovableClock,
    private val taskSeeder: DemoTaskSeeder,
    private val historyChanges: UsageHistoryChanges,
) {
    private val demoDataLoaded = MutableStateFlow(prefs.contains(KEY_SEEDED_FOR))
    private val timeTravelling = MutableStateFlow(false)
    private val quickMapDwell = MutableStateFlow(false)

    val isDemoDataLoaded: StateFlow<Boolean> = demoDataLoaded.asStateFlow()

    // While true the monitor records nothing (system event times are real, mixing them with a moved clock drifts, #20)
    // but still shows the pause screen, judged on the moved clock.
    val isTimeTravelling: StateFlow<Boolean> = timeTravelling.asStateFlow()

    // Switched only from the debug "Demo controls": the map counts 10 s near a place as a visit.
    val isQuickMapDwellOn: StateFlow<Boolean> = quickMapDwell.asStateFlow()

    fun setQuickMapDwell(on: Boolean) {
        quickMapDwell.value = on
    }

    suspend fun loadDemoData() {
        if (prefs.contains(KEY_SEEDED_FOR)) return
        val today = LocalDate.now(clock)
        val packages = taggedPackagesOrDefaults(settings)
        repository.recordPoll(emptyList(), demoHourlyUsage(today, packages.toList()))
        taskSeeder.seed()
        prefs.edit().putString(KEY_SEEDED_FOR, today.toString()).putStringSet(KEY_SEEDED_PACKAGES, packages).apply()
        historyChanges.markChanged()
        demoDataLoaded.value = true
    }

    suspend fun clearDemoData() {
        val seededFor = prefs.getString(KEY_SEEDED_FOR, null) ?: return
        val packages = prefs.getStringSet(KEY_SEEDED_PACKAGES, emptySet()).orEmpty().toList()
        repository.subtractMinutes(demoHourlyUsage(LocalDate.parse(seededFor), packages))
        taskSeeder.clear()
        prefs.edit().remove(KEY_SEEDED_FOR).remove(KEY_SEEDED_PACKAGES).apply()
        historyChanges.markChanged()
        demoDataLoaded.value = false
    }

    // The flag goes up before the clock moves, so the monitor never polls with a moved clock.
    fun moveClockBy(duration: Duration) {
        timeTravelling.value = true
        clock.offset = clock.offset.plus(duration)
    }

    // Any day and time from the debug panel; same flag-first order as moveClockBy.
    fun setClockTo(target: LocalDateTime) {
        timeTravelling.value = true
        clock.setTo(target.atZone(clock.zone).toInstant())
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

    // "Delete all my data" has emptied the tables and preferences; the process lives on, so its clock and flags are reset too.
    fun forgetAfterDataDeleted() {
        backToRealTime()
        demoDataLoaded.value = false
        quickMapDwell.value = false
    }

    private suspend fun jumpTo(fromWindowStart: (Instant) -> Instant): Boolean {
        val now = clock.instant()
        val nextStart = riskyWindows.current().minOfOrNull { it.nextStart(now, clock.zone) } ?: return false
        timeTravelling.value = true
        clock.setTo(fromWindowStart(nextStart))
        return true
    }
}
