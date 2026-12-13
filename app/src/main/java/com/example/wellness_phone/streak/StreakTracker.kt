package com.example.wellness_phone.streak

import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.viewmodel.usageDayStarts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import java.time.Instant

// Counted from every completion each time, with nothing else stored (decision on #16): completions are only
// deleted by demo mode's clear, so the best streak and total active days never go down in real use.
class StreakTracker(
    private val tasks: TasksRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
    private val dayStarts: Flow<Instant> = usageDayStarts(clock),
) {
    // Null while the streak is switched off in Profile. The clock is read on each new completion or setting, and
    // when a new usage day starts, so "this week" moves on at the week's start without waiting for a completion.
    fun observe(): Flow<StreakSummary?> =
        combine(settings.observeSettings(), tasks.observeCompletionsSince(Instant.EPOCH), dayStarts) { stored, completions, _ ->
            if (stored.streakEnabled) summaryOf(completions) else null
        }

    private fun summaryOf(completions: List<TaskCompletionEntity>): StreakSummary =
        weeklyStreak(completions.map { Instant.ofEpochMilli(it.completedAtMillis) }, clock.instant(), clock.zone)
}
