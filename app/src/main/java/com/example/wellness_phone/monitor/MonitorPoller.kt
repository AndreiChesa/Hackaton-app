package com.example.wellness_phone.monitor

import com.example.wellness_phone.nudge.Nudge
import com.example.wellness_phone.nudge.NudgeDetector
import com.example.wellness_phone.time.MovableClock
import java.time.Instant

/**
 * One monitor tick. On real time it records usage and checks for a pause screen. During demo time travel it
 * records nothing (system event times are real, mixing them with a moved clock corrupts the history) but still
 * checks for a pause screen with the moved clock. The first tick back on real time catches up from the last
 * stored event.
 */
class MonitorPoller(
    private val recorder: UsageRecorder,
    private val timeTravelForeground: TimeTravelForeground,
    private val nudgeDetector: NudgeDetector,
    private val clock: MovableClock,
    private val isTimeTravelling: () -> Boolean,
    private val reportForegroundPackage: (String?) -> Unit,
    private val showNudge: (Nudge) -> Unit,
) {
    // Recording reads real time, so a clock moved halfway through a poll can never reach the stored history.
    suspend fun poll() {
        if (isTimeTravelling()) return checkWithoutRecording()
        val now = clock.realInstant()
        timeTravelForeground.reset()
        recorder.catchUpTo(now)
        checkForeground(recorder.openPackage, now)
        recorder.deleteOldEventsOncePerDay(now)
    }

    suspend fun screenOff() {
        if (isTimeTravelling()) {
            timeTravelForeground.reset()
        } else {
            recorder.closeOpenAppAt(clock.realInstant())
        }
        reportForegroundPackage(null)
    }

    private suspend fun checkWithoutRecording() {
        val foregroundPackage = timeTravelForeground.openPackageAt(clock.realInstant())
        checkForeground(foregroundPackage, clock.instant())
    }

    private suspend fun checkForeground(foregroundPackage: String?, now: Instant) {
        reportForegroundPackage(foregroundPackage)
        val nudge = nudgeDetector.check(foregroundPackage, now) ?: return
        showNudge(nudge)
    }
}
