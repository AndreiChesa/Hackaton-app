package com.example.wellness_phone.headsup

import android.content.Context
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.NotificationBudget
import com.example.wellness_phone.data.NotificationKind
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.monitor.logLoopFailure
import com.example.wellness_phone.monitor.runLoopStep
import com.example.wellness_phone.nudge.activeTasksOrPlaceholders
import kotlinx.coroutines.delay
import java.time.Clock

private const val CHECK_INTERVAL_MS = 60_000L
private const val TAG = "HeadsUp"
// Issue #8: opt-in heads-up, at most one a day, inside the shared 3-a-day budget.
private const val MAX_HEADS_UPS_PER_DAY = 1

/**
 * Poll-based: the monitor service runs anyway, so each minute we ask "is a risky window starting within the lead time?".
 * No AlarmManager, no exact-alarm permission, and the answer always uses fresh data and the injected clock.
 */
class HeadsUpScheduler(
    private val context: Context,
    private val riskyWindows: LearnedRiskyWindows,
    private val settings: SettingsRepository,
    private val tasks: TasksRepository,
    private val budget: NotificationBudget,
    private val clock: Clock,
    private val lastSeenPlaces: suspend () -> List<String> = { emptyList() },
) {
    suspend fun runWhile(active: () -> Boolean) {
        val onFailure = logLoopFailure(TAG)
        while (active()) {
            runLoopStep(onFailure) { checkNow() }
            delay(CHECK_INTERVAL_MS)
        }
    }

    suspend fun checkNow() {
        if (!settings.settings().headsUpEnabled) return
        if (budget.shownToday(NotificationKind.HEADS_UP) >= MAX_HEADS_UPS_PER_DAY) return
        val now = clock.instant()
        val due = dueHeadsUp(riskyWindows.current(), now, clock.zone, budget.handledWindowStarts()) ?: return
        if (!budget.canShow()) return
        // Not counted as shown when it cannot be posted, so it still comes once notifications are allowed.
        if (!HeadsUpNotifier.canPost(context)) return
        // Record first so a crash or a second check can never send a second heads-up for the same window.
        budget.recordShown(NotificationKind.HEADS_UP, due.start.toEpochMilli())
        HeadsUpNotifier.show(context, due.window, due.start.toEpochMilli(), taskTitles())
    }

    /** Debug: shows the notification for the top window now, ignoring time, cap and log. Null if there is no window. */
    suspend fun showNowForDebug(): Boolean {
        val window = riskyWindows.current().firstOrNull() ?: return false
        HeadsUpNotifier.show(context, window, clock.millis(), taskTitles())
        return true
    }

    private suspend fun taskTitles(): List<String> =
        activeTasksOrPlaceholders(tasks, usageDayStart(clock.instant(), clock.zone), lastSeenPlaces).map { it.title }
}
