package com.example.wellness_phone.nudge

import com.example.wellness_phone.detection.DetectionThresholds
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

// In memory like NudgeSnooze: after a process restart the first poll counts as an open, which only means one extra pause.
class AppOpenTracker {
    private val lastSeen = ConcurrentHashMap<String, Instant>()

    /** Records [packageName] as seen now; true when it was never seen or was away for at least a minute. */
    fun isNewOpen(packageName: String, now: Instant): Boolean {
        val previous = lastSeen.put(packageName, now) ?: return true
        // Seen "in the future" means demo time travel moved the clock back since, so it counts as away.
        if (previous > now) return true
        return Duration.between(previous, now) >= DetectionThresholds.AWAY_BEFORE_NEW_OPEN
    }

    // The pause screen is our own app in the foreground, so time spent on it must not count as time away.
    fun markSeen(packageName: String, now: Instant) {
        lastSeen[packageName] = now
    }
}
