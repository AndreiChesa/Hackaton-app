package com.example.wellness_phone.detection

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

// Declaration order is the priority when several reasons hold at once. OPENED is a plain open with no risk reason.
// OVER_BUDGET is never raised any more (the step-down budget was cut in issue #1); it stays so logged rows still parse.
enum class FlagReason { AFTER_WIND_DOWN, OVER_BUDGET, RISKY_HOUR, LONG_SESSION, OPENED }

data class RiskFlag(val packageName: String, val at: Instant, val reason: FlagReason)

data class DetectionInput(
    val intervals: List<ForegroundInterval>,
    val tagged: Set<String>,
    // Null while wind-down is switched off, so it is never a reason.
    val windDown: LocalTime?,
    val riskyWindows: List<RiskyWindow> = emptyList(),
    val existingFlags: List<RiskFlag>,
    // When the pause last answered with "Open anyway" appeared; the user is not in the app while it is up.
    val openedAnywayAt: Instant? = null,
)

/** The highest-priority risk reason active now for the tagged app in the foreground, or null when none holds. */
fun evaluateRisk(input: DetectionInput, now: Instant, zone: ZoneId): RiskFlag? {
    val current = currentTaggedApp(input, now) ?: return null
    val activeReasons = activeReasonStarts(input, now, zone)
    val reason = FlagReason.entries.firstOrNull { it in activeReasons } ?: return null
    return RiskFlag(current, now, reason)
}

/**
 * Issue #1: the pause shows once the user has spent 15 minutes in the session since the last "Open anyway",
 * so it comes back 15 minutes after each "Open anyway". A long-session flag logged since then gives null.
 */
fun longSessionFlag(input: DetectionInput, now: Instant): RiskFlag? {
    val current = currentTaggedApp(input, now) ?: return null
    val sessionRiskyAt = longSessionSince(input, now) ?: return null
    if (input.existingFlags.any { it.isFor(current, FlagReason.LONG_SESSION) && it.at >= sessionRiskyAt }) return null
    return RiskFlag(current, now, FlagReason.LONG_SESSION)
}

private fun currentTaggedApp(input: DetectionInput, now: Instant): String? {
    val current = input.intervals.lastOrNull { it.start <= now && now <= it.end } ?: return null
    return current.packageName.takeIf { it in input.tagged }
}

private fun RiskFlag.isFor(packageName: String, reason: FlagReason) =
    this.packageName == packageName && this.reason == reason

private fun activeReasonStarts(input: DetectionInput, now: Instant, zone: ZoneId): Map<FlagReason, Instant> =
    buildMap {
        input.windDown?.let { windDownSince(now, it, zone) }?.let { put(FlagReason.AFTER_WIND_DOWN, it) }
        riskyHourSince(input.riskyWindows, now, zone)?.let { put(FlagReason.RISKY_HOUR, it) }
        longSessionSince(input, now)?.let { put(FlagReason.LONG_SESSION, it) }
    }

private fun riskyHourSince(windows: List<RiskyWindow>, now: Instant, zone: ZoneId): Instant? =
    windows.mapNotNull { it.activeSince(now, zone) }.minOrNull()

private fun longSessionSince(input: DetectionInput, now: Instant): Instant? {
    val liveSession = buildTaggedSessions(input.intervals, input.tagged)
        .lastOrNull { it.start <= now && now <= it.end } ?: return null
    val countFrom = input.openedAnywayAt?.takeIf { it in liveSession.start..now } ?: liveSession.start
    return liveSession.riskyAt(input.intervals, countFrom)?.takeIf { it <= now }
}
