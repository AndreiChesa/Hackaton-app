package com.example.wellness_phone.detection

import java.time.Duration
import java.time.Instant

data class TaggedSession(
    val start: Instant,
    val end: Instant,
    val activeTime: Duration,
    val packages: Set<String>,
)

fun buildTaggedSessions(intervals: List<ForegroundInterval>, tagged: Set<String>): List<TaggedSession> {
    val sessions = mutableListOf<TaggedSession>()
    for (interval in intervals.filter { it.packageName in tagged }.sortedBy { it.start }) {
        val last = sessions.lastOrNull()
        if (last != null && last.continuesWith(interval)) {
            sessions[sessions.lastIndex] = last.extendedWith(interval)
        } else {
            sessions += interval.toSession()
        }
    }
    return sessions
}

/** The instant this session's tagged time counted from [from] reached [DetectionThresholds.RISKY_SESSION_DURATION], or null. */
fun TaggedSession.riskyAt(intervals: List<ForegroundInterval>, from: Instant = start): Instant? {
    if (activeTime < DetectionThresholds.RISKY_SESSION_DURATION) return null
    return intervalsInside(intervals)
        .mapNotNull { it.partFrom(from) }
        .instantWhenTotalReaches(DetectionThresholds.RISKY_SESSION_DURATION)
}

private fun TaggedSession.continuesWith(interval: ForegroundInterval): Boolean =
    Duration.between(end, interval.start) < DetectionThresholds.SWITCH_AWAY_TOLERANCE

private fun TaggedSession.extendedWith(interval: ForegroundInterval) = copy(
    end = maxOf(end, interval.end),
    activeTime = activeTime.plus(interval.length),
    packages = packages + interval.packageName,
)

private fun ForegroundInterval.partFrom(instant: Instant): ForegroundInterval? = when {
    end <= instant -> null
    start >= instant -> this
    else -> copy(start = instant)
}

private fun ForegroundInterval.toSession() = TaggedSession(start, end, length, setOf(packageName))

private fun TaggedSession.intervalsInside(intervals: List<ForegroundInterval>) = intervals
    .filter { it.packageName in packages && it.start >= start && it.end <= end }
    .sortedBy { it.start }
