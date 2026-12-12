package com.example.wellness_phone.monitor

import com.example.wellness_phone.detection.ForegroundInterval
import com.example.wellness_phone.detection.UsageEvent
import com.example.wellness_phone.detection.UsageEventType
import com.example.wellness_phone.detection.buildForegroundIntervals
import java.time.Instant

/** Turns polled events into foreground time not counted before, so each poll adds only the new minutes. */
class ForegroundTracker {
    var openPackage: String? = null
        private set
    private var countedUntil: Instant? = null

    fun advance(newEvents: List<UsageEvent>, now: Instant): List<ForegroundInterval> {
        val from = countedUntil ?: newEvents.minOfOrNull { it.at } ?: now
        if (now <= from) return emptyList()
        val events = listOfNotNull(stillOpenEventAt(from)) + newEvents.map { it.notBefore(from) }
        val intervals = buildForegroundIntervals(events, now)
        openPackage = intervals.lastOrNull()?.takeIf { it.end == now }?.packageName
        countedUntil = now
        return intervals
    }

    // The screen-off event can reach queryEvents late; this stops the open app from counting while the screen is off.
    fun closeAt(now: Instant): List<ForegroundInterval> {
        val intervals = advance(emptyList(), now)
        openPackage = null
        return intervals
    }

    private fun stillOpenEventAt(from: Instant): UsageEvent? =
        openPackage?.let { UsageEvent(from, UsageEventType.APP_FOREGROUND, it) }

    // An event that shows up after its time was already counted is treated as happening at the end of that count.
    private fun UsageEvent.notBefore(from: Instant): UsageEvent = if (at < from) copy(at = from) else this
}
