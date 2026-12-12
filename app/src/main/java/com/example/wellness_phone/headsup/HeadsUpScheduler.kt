package com.example.wellness_phone.headsup

import android.content.Context
import com.example.wellness_phone.data.NotificationBudget
import com.example.wellness_phone.data.NotificationKind
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.HourBucket
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.buildRiskGrid
import com.example.wellness_phone.detection.topRiskyWindows
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.LocalDate

private const val CHECK_INTERVAL_MS = 60_000L
private const val GRID_DAYS = (DetectionThresholds.GRID_WEEKS * 7).toLong()
// Issue #8: opt-in heads-up, at most one a day, inside the shared 3-a-day budget.
private const val MAX_HEADS_UPS_PER_DAY = 1

/**
 * Poll-based: the monitor service runs anyway, so each minute we ask "is a risky window starting within the lead time?".
 * No AlarmManager, no exact-alarm permission, and the answer always uses fresh data and the injected clock.
 */
class HeadsUpScheduler(
    private val context: Context,
    private val repository: UsageRepository,
    private val budget: NotificationBudget,
    private val clock: Clock,
    private val taggedApps: TaggedAppsSource = DefaultTaggedApps,
    private val tasks: TaskSource = HardcodedTasks,
    private val settings: HeadsUpSettingsSource = DefaultHeadsUpSettings,
) {
    suspend fun runWhile(active: () -> Boolean) {
        while (active()) {
            checkNow()
            delay(CHECK_INTERVAL_MS)
        }
    }

    suspend fun checkNow() {
        if (!settings.enabled()) return
        if (budget.shownToday(NotificationKind.HEADS_UP) >= MAX_HEADS_UPS_PER_DAY) return
        val now = clock.instant()
        val due = dueHeadsUp(riskyWindows(), now, clock.zone, budget.handledWindowStarts()) ?: return
        if (!budget.canShow()) return
        // Record first so a crash or a second check can never send a second heads-up for the same window.
        budget.recordShown(NotificationKind.HEADS_UP, due.start.toEpochMilli())
        HeadsUpNotifier.show(context, due.window, due.start.toEpochMilli(), tasks.titles())
    }

    /** Debug: shows the notification for the top window now, ignoring time, cap and log. Null if there is no window. */
    suspend fun showNowForDebug(): Boolean {
        val window = riskyWindows().firstOrNull() ?: return false
        HeadsUpNotifier.show(context, window, clock.millis(), tasks.titles())
        return true
    }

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
