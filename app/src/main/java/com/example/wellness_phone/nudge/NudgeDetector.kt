package com.example.wellness_phone.nudge

import android.content.res.Resources
import com.example.wellness_phone.data.HourlyUsageEntity
import com.example.wellness_phone.data.NudgeRepository
import com.example.wellness_phone.data.UsageHistoryChanges
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.DAYS_PER_WEEK
import com.example.wellness_phone.detection.DetectionInput
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.detection.ForegroundInterval
import com.example.wellness_phone.detection.HourBucket
import com.example.wellness_phone.detection.RiskFlag
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.activeSince
import com.example.wellness_phone.detection.buildForegroundIntervals
import com.example.wellness_phone.detection.buildRiskGrid
import com.example.wellness_phone.detection.buildTaggedSessions
import com.example.wellness_phone.detection.evaluateRisk
import com.example.wellness_phone.detection.longSessionFlag
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.monitor.toUsageEvent
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class Nudge(val id: Long, val packageName: String, val reason: FlagReason, val reasonText: String)

// Flags from the previous usage day still count: a long session or risky window can straddle 04:00.
private val FLAG_LOOKBACK: Duration = Duration.ofDays(1)

/** Issue #9: a pause on every open of a tagged app after a minute away, and once when a session passes 20 minutes. */
class NudgeDetector(
    private val usage: UsageRepository,
    private val historyChanges: UsageHistoryChanges,
    private val nudges: NudgeRepository,
    private val settingsSource: NudgeSettingsSource,
    private val opens: AppOpenTracker,
    private val zone: ZoneId,
    private val resources: Resources,
    private val appName: (packageName: String) -> String,
) {
    private var cachedWindows: Pair<WindowsKey, List<RiskyWindow>>? = null

    suspend fun check(foregroundPackage: String?, now: Instant): Nudge? {
        if (foregroundPackage == null) return null
        // Tracked before the settings check, so the time away is right when the pause screen is switched back on.
        val isNewOpen = opens.isNewOpen(foregroundPackage, now)
        val settings = settingsSource.current()
        if (!settings.enabled || foregroundPackage !in settings.taggedApps) return null
        val input = detectionInput(settings, now)
        val flag = if (isNewOpen) openFlag(input, foregroundPackage, now) else longSessionFlag(input, now)
        if (flag == null) return null
        val id = nudges.record(flag)
        return Nudge(id, flag.packageName, flag.reason, reasonText(flag, input))
    }

    // Logged events can lag the poll by a moment, and during demo time travel nothing is logged at all,
    // so the app in front counts as open now even before its interval shows up.
    private fun openFlag(input: DetectionInput, packageName: String, now: Instant): RiskFlag {
        val reason = evaluateRisk(input.withOpenNow(packageName, now), now, zone)?.reason ?: FlagReason.OPENED
        return RiskFlag(packageName, now, reason)
    }

    private suspend fun detectionInput(settings: NudgeSettings, now: Instant): DetectionInput {
        val dayStart = usageDayStart(now, zone)
        val events = usage.eventsBetween(dayStart, now).map { it.toUsageEvent() }
        return DetectionInput(
            intervals = buildForegroundIntervals(events, now),
            tagged = settings.taggedApps,
            windDown = settings.windDown.takeIf { settings.windDownEnabled },
            riskyWindows = riskyWindows(settings.taggedApps, now),
            existingFlags = nudges.flagsSince(dayStart.minus(FLAG_LOOKBACK)),
        )
    }

    // The grid only changes once a day (or when demo data rewrites past days), so it is not rebuilt on every poll.
    private suspend fun riskyWindows(tagged: Set<String>, now: Instant): List<RiskyWindow> {
        val key = WindowsKey(now.atZone(zone).toLocalDate(), tagged, historyChanges.versions.value)
        cachedWindows?.takeIf { it.first == key }?.let { return it.second }
        val windows = buildRiskyWindows(key)
        cachedWindows = key to windows
        return windows
    }

    private suspend fun buildRiskyWindows(key: WindowsKey): List<RiskyWindow> {
        val gridDays = (DetectionThresholds.GRID_WEEKS * DAYS_PER_WEEK).toLong()
        val rows = usage.hourlyUsageBetween(key.today.minusDays(gridDays), key.today.minusDays(1))
        // Days count as observed from the first recorded hour of any app, so quiet days lower the average.
        val observedFrom = rows.minOfOrNull { LocalDate.parse(it.date) } ?: return emptyList()
        val buckets = rows.filter { it.packageName in key.tagged }.map { it.toBucket() }
        return topRiskyWindows(buildRiskGrid(buckets, observedFrom, key.today))
    }

    private fun reasonText(flag: RiskFlag, input: DetectionInput): String = when (flag.reason) {
        // Only raised while wind-down is on, so the time is there.
        FlagReason.AFTER_WIND_DOWN -> windDownText(resources, checkNotNull(input.windDown))
        FlagReason.RISKY_HOUR -> riskyHourText(resources, activeWindowStartHour(input, flag.at))
        FlagReason.LONG_SESSION -> longSessionText(resources, appName(flag.packageName), liveSessionMinutes(input))
        // OVER_BUDGET is never raised any more; see FlagReason.
        FlagReason.OVER_BUDGET, FlagReason.OPENED -> openedText(resources, appName(flag.packageName))
    }

    private fun activeWindowStartHour(input: DetectionInput, now: Instant): Int =
        input.riskyWindows.first { it.activeSince(now, zone) != null }.startHour

    private fun liveSessionMinutes(input: DetectionInput): Long =
        buildTaggedSessions(input.intervals, input.tagged).last().activeTime.toMinutes()
}

private fun DetectionInput.withOpenNow(packageName: String, now: Instant): DetectionInput {
    val openNow = intervals.lastOrNull { it.start <= now && now <= it.end }
    if (openNow?.packageName == packageName) return this
    return copy(intervals = intervals + ForegroundInterval(packageName, now, now))
}

private data class WindowsKey(val today: LocalDate, val tagged: Set<String>, val historyVersion: Int)

private fun HourlyUsageEntity.toBucket() = HourBucket(LocalDate.parse(date), hour, minutes)
