package com.example.wellness_phone.detection

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

// Declaration order is the priority when several reasons hold at once.
enum class FlagReason { AFTER_WIND_DOWN, OVER_BUDGET, RISKY_HOUR, LONG_SESSION }

data class RiskFlag(val packageName: String, val at: Instant, val reason: FlagReason)

data class DetectionInput(
    val intervals: List<ForegroundInterval>,
    val tagged: Set<String>,
    val windDown: LocalTime,
    val dailyBudget: Duration,
    val riskyWindows: List<RiskyWindow> = emptyList(),
    val existingFlags: List<RiskFlag>,
)

/**
 * A risky window is the continuous stretch in which the highest-priority active reason holds.
 * Issue #1 allows one nudge per tagged app per risky window, so an app already flagged for that reason
 * in this stretch gets null.
 */
fun evaluateRisk(input: DetectionInput, now: Instant, zone: ZoneId): RiskFlag? {
    val current = input.intervals.lastOrNull { it.start <= now && now <= it.end } ?: return null
    if (current.packageName !in input.tagged) return null

    val activeReasons = activeReasonStarts(input, now, zone)
    val reason = FlagReason.entries.firstOrNull { it in activeReasons } ?: return null
    val windowStart = activeReasons.getValue(reason)
    if (input.existingFlags.any { it.isFor(current.packageName, reason) && it.at >= windowStart }) return null

    return RiskFlag(current.packageName, now, reason)
}

private fun RiskFlag.isFor(packageName: String, reason: FlagReason) =
    this.packageName == packageName && this.reason == reason

private fun activeReasonStarts(input: DetectionInput, now: Instant, zone: ZoneId): Map<FlagReason, Instant> =
    buildMap {
        windDownSince(now, input.windDown, zone)?.let { put(FlagReason.AFTER_WIND_DOWN, it) }
        budgetExceededAt(input, now, zone)?.let { put(FlagReason.OVER_BUDGET, it) }
        riskyHourSince(input.riskyWindows, now, zone)?.let { put(FlagReason.RISKY_HOUR, it) }
        longSessionSince(input, now)?.let { put(FlagReason.LONG_SESSION, it) }
    }

private fun budgetExceededAt(input: DetectionInput, now: Instant, zone: ZoneId): Instant? {
    val dayStart = usageDayStart(now, zone)
    return input.intervals
        .filter { it.packageName in input.tagged }
        .mapNotNull { it.clippedTo(dayStart, now) }
        .sortedBy { it.start }
        .instantWhenTotalReaches(input.dailyBudget)
}

private fun riskyHourSince(windows: List<RiskyWindow>, now: Instant, zone: ZoneId): Instant? =
    windows.mapNotNull { it.activeSince(now, zone) }.minOrNull()

private fun longSessionSince(input: DetectionInput, now: Instant): Instant? {
    val liveSession = buildTaggedSessions(input.intervals, input.tagged)
        .lastOrNull { it.start <= now && now <= it.end } ?: return null
    return liveSession.riskyAt(input.intervals)?.takeIf { it <= now }
}
