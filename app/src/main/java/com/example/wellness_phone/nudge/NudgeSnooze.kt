package com.example.wellness_phone.nudge

import com.example.wellness_phone.detection.DetectionThresholds
import java.time.Instant

// Kept in memory: the monitor service keeps the process alive, and losing a break on a restart only means an earlier nudge.
class NudgeSnooze {
    @Volatile
    private var snoozedUntil: Instant? = null

    fun startBreak(now: Instant) {
        snoozedUntil = now.plus(DetectionThresholds.NUDGE_BREAK)
    }

    fun isActive(now: Instant): Boolean = snoozedUntil?.let { now < it } ?: false
}
