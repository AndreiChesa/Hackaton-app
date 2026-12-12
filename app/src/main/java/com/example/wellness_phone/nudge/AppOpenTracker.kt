package com.example.wellness_phone.nudge

import com.example.wellness_phone.detection.DetectionThresholds
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

// Kept in memory: after a process restart the first poll counts as an open, which only means one extra pause.
class AppOpenTracker {
    private val lastSeen = ConcurrentHashMap<String, Instant>()
    private val leftAt = ConcurrentHashMap<String, Instant>()

    /** Records [packageName] as seen now; true when it was never seen, was left at the pause screen, or was away for at least a minute. */
    fun isNewOpen(packageName: String, now: Instant): Boolean {
        if (reopenedAfterLeaving(packageName, now)) {
            lastSeen[packageName] = now
            return true
        }
        val previous = lastSeen.put(packageName, now) ?: return true
        // Seen "in the future" means demo time travel moved the clock back since, so it counts as away.
        if (previous > now) return true
        return Duration.between(previous, now) >= DetectionThresholds.AWAY_BEFORE_NEW_OPEN
    }

    // "Open anyway" is the only choice that earns the minute of quiet; time on the pause screen is not time away.
    fun markSeen(packageName: String, now: Instant) {
        leftAt.remove(packageName)
        lastSeen[packageName] = now
    }

    /** The user left [packageName] at the pause screen without "Open anyway", so the next open pauses again. */
    fun markLeft(packageName: String, now: Instant) {
        leftAt[packageName] = now
    }

    // The app can still be reported in front for a moment after the pause screen closes it; that is not a reopen.
    private fun reopenedAfterLeaving(packageName: String, now: Instant): Boolean {
        val left = leftAt[packageName] ?: return false
        val stillClosing = now >= left && Duration.between(left, now) < DetectionThresholds.CLOSING_GRACE
        if (stillClosing) return false
        leftAt.remove(packageName)
        return true
    }
}
