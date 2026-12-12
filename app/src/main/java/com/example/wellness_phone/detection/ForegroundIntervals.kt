package com.example.wellness_phone.detection

import java.time.Duration
import java.time.Instant

data class ForegroundInterval(val packageName: String, val start: Instant, val end: Instant) {
    val length: Duration get() = Duration.between(start, end)
}

fun buildForegroundIntervals(events: List<UsageEvent>, now: Instant): List<ForegroundInterval> {
    val builder = IntervalBuilder()
    events.sortedBy { it.at }.forEach(builder::apply)
    builder.closeAt(now)
    return builder.intervals
}

fun ForegroundInterval.clippedTo(from: Instant, to: Instant): ForegroundInterval? {
    val clipped = copy(start = maxOf(start, from), end = minOf(end, to))
    return if (clipped.end > clipped.start) clipped else null
}

/** The instant at which the summed length of these chronological intervals reaches [target]. */
fun List<ForegroundInterval>.instantWhenTotalReaches(target: Duration): Instant? {
    var remaining = target
    for (interval in this) {
        if (interval.length >= remaining) return interval.start.plus(remaining)
        remaining = remaining.minus(interval.length)
    }
    return null
}

private class IntervalBuilder {
    val intervals = mutableListOf<ForegroundInterval>()
    private var openPackage: String? = null
    private var openSince: Instant? = null

    // Resume and pause are per activity and UsageEvent has no class name, so count the open app's resumed activities.
    private var openActivities = 0

    fun apply(event: UsageEvent) {
        when (event.type) {
            UsageEventType.APP_FOREGROUND -> resume(event)
            // Android delivers the next app's resume before the previous app's pause, so a late pause is ignored.
            UsageEventType.APP_BACKGROUND -> if (event.packageName == openPackage) pause(event.at)
            UsageEventType.SCREEN_OFF, UsageEventType.KEYGUARD_SHOWN -> closeAt(event.at)
            UsageEventType.SCREEN_ON, UsageEventType.KEYGUARD_HIDDEN -> Unit
        }
    }

    fun closeAt(end: Instant) {
        val packageName = openPackage ?: return
        val start = openSince ?: return
        if (end > start) intervals += ForegroundInterval(packageName, start, end)
        openPackage = null
        openSince = null
        openActivities = 0
    }

    private fun resume(event: UsageEvent) {
        val packageName = event.packageName ?: return
        if (packageName != openPackage) {
            closeAt(event.at)
            openPackage = packageName
            openSince = event.at
        }
        openActivities++
    }

    private fun pause(at: Instant) {
        openActivities--
        if (openActivities == 0) closeAt(at)
    }
}
