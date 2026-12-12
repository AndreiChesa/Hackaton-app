package com.example.wellness_phone.monitor

import com.example.wellness_phone.detection.UsageEvent
import java.time.Duration
import java.time.Instant

// Long enough to see the app that was opened before the clock moved; the debug screen is in front then anyway.
private val FIRST_READ_LOOKBACK: Duration = Duration.ofHours(1)

/**
 * Which app is in front during demo time travel (#20). System event times are real, so they are read on
 * real time and kept in memory only: nothing here is stored, so the recorded history stays clean.
 */
class TimeTravelForeground(private val readEvents: (from: Instant, to: Instant) -> List<UsageEvent>) {
    private var tracker = ForegroundTracker()
    private var readUntil: Instant? = null

    fun openPackageAt(realNow: Instant): String? {
        val from = readUntil ?: realNow.minus(FIRST_READ_LOOKBACK)
        if (realNow <= from) return tracker.openPackage
        tracker.advance(readEvents(from, realNow), realNow)
        readUntil = realNow
        return tracker.openPackage
    }

    fun reset() {
        tracker = ForegroundTracker()
        readUntil = null
    }
}
