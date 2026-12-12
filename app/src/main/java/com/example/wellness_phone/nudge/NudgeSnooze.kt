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

    // A break that ends more than one break length ahead was started on a moved demo clock that has since gone back.
    fun isActive(now: Instant): Boolean {
        val until = snoozedUntil ?: return false
        return now < until && until <= now.plus(DetectionThresholds.NUDGE_BREAK)
    }
}
