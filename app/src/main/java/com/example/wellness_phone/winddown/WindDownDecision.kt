package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.activeSince
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.detection.windDownSince
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

enum class DisplayState { NONE, WIND_DOWN, RISKY_HOUR }

data class Decision(
    val state: DisplayState,
    val window: RiskyWindow? = null,
    val windowStart: Instant? = null,
)

/** One-tap ends and the demo trigger, remembered across restarts. */
data class EndMarks(
    // Usage-day start of the night the user ended; a new usage day (04:00) starts clean.
    val nightEndedFor: Instant? = null,
    val windowEndedAt: Instant? = null,
    val forcedOn: Boolean = false,
)

val NO_DISPLAY_CHANGE = Decision(DisplayState.NONE)

// Ends dated after now were made while the demo clock was moved ahead; at real time they would keep the next run in color.
fun EndMarks.withoutEndsAfter(now: Instant): EndMarks = copy(
    nightEndedFor = nightEndedFor?.takeUnless { it > now },
    windowEndedAt = windowEndedAt?.takeUnless { it > now },
)

fun decideDisplayState(
    now: Instant,
    zone: ZoneId,
    windDown: LocalTime,
    riskyWindows: List<RiskyWindow>,
    settings: WindDownSettings,
    marks: EndMarks,
): Decision {
    if (marks.forcedOn) return Decision(DisplayState.WIND_DOWN)
    val inWindDown = settings.windDownEnabled && windDownSince(now, windDown, zone) != null
    // Wind-down wins over a risky window; once ended for tonight, nothing turns gray again before 04:00.
    if (inWindDown) {
        val endedTonight = marks.nightEndedFor == usageDayStart(now, zone)
        return if (endedTonight) NO_DISPLAY_CHANGE else Decision(DisplayState.WIND_DOWN)
    }
    if (!settings.riskyGrayscaleEnabled) return NO_DISPLAY_CHANGE
    for (window in riskyWindows) {
        val start = window.activeSince(now, zone) ?: continue
        if (start == marks.windowEndedAt) return NO_DISPLAY_CHANGE
        return Decision(DisplayState.RISKY_HOUR, window, start)
    }
    return NO_DISPLAY_CHANGE
}
