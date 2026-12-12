package com.example.wellness_phone.monitor

import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.ForegroundInterval
import com.example.wellness_phone.detection.UsageEvent
import com.example.wellness_phone.detection.usageDayStart
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

// The system keeps roughly a week of events; on an empty database that is the history the risk grid gets on day one.
private val BACKFILL_PERIOD: Duration = Duration.ofDays(7)

// Issue #6: raw events are kept 7 days, hourly totals are kept.
private val RAW_EVENT_RETENTION: Duration = Duration.ofDays(7)

/** Reads system events since the last stored one and stores them with the foreground minutes they add. */
class UsageRecorder(
    private val repository: UsageRepository,
    private val currentZone: () -> ZoneId,
    private val readEvents: (from: Instant, to: Instant) -> List<UsageEvent>,
) {
    // Asked for on every use, so a time-zone change on the phone applies at once.
    private val zone: ZoneId get() = currentZone()

    private val tracker = ForegroundTracker()
    private var lastCleanupDayStart: Instant? = null

    val openPackage: String? get() = tracker.openPackage

    suspend fun catchUpTo(now: Instant) {
        val from = repository.nextPollStart() ?: now.minus(BACKFILL_PERIOD)
        for (window in pollWindows(from, now)) {
            val events = readEvents(window.from, window.to)
            val counted = tracker.advance(events, window.to)
            repository.recordPoll(events.map { it.toEntity() }, hourlyRows(counted))
        }
    }

    suspend fun closeOpenAppAt(now: Instant) {
        repository.recordPoll(emptyList(), hourlyRows(tracker.closeAt(now)))
    }

    suspend fun deleteOldEventsOncePerDay(now: Instant) {
        val dayStart = usageDayStart(now, zone)
        if (dayStart == lastCleanupDayStart) return
        repository.deleteEventsBefore(now.minus(RAW_EVENT_RETENTION))
        lastCleanupDayStart = dayStart
    }

    // Every package is aggregated, not only tagged ones, so an app tagged later already has history (filter at read time).
    private fun hourlyRows(intervals: List<ForegroundInterval>) = splitIntoHourlyMinutes(intervals, zone).map { it.toEntity() }
}
