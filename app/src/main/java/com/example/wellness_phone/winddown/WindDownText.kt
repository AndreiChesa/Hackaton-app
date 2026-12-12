package com.example.wellness_phone.winddown

import android.content.res.Resources
import com.example.wellness_phone.R
import com.example.wellness_phone.detection.DetectionThresholds
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")

/** What the phone really got: a gray screen (grayscale or the rule's device effect) and quiet notifications. */
data class AppliedEffects(val gray: Boolean, val quiet: Boolean) {
    companion object {
        val NOTHING = AppliedEffects(gray = false, quiet = false)
    }
}

data class NoticeFacts(val decision: Decision, val windDown: LocalTime, val applied: AppliedEffects)

data class NoticeText(val title: String, val body: String, val action: String)

/** The facts for the status notice, or null when there is nothing true to say (nothing changed on the phone). */
fun noticeFacts(decision: Decision, windDown: LocalTime, applied: AppliedEffects): NoticeFacts? {
    val worthTelling = when (decision.state) {
        DisplayState.NONE -> false
        DisplayState.WIND_DOWN -> applied.gray || applied.quiet
        // The usual-hours rule never quiets notifications, so only gray is news.
        DisplayState.RISKY_HOUR -> applied.gray
    }
    return if (worthTelling) NoticeFacts(decision, windDown, applied) else null
}

fun windDownNoticeText(res: Resources, facts: NoticeFacts): NoticeText? = when (facts.decision.state) {
    DisplayState.NONE -> null
    DisplayState.WIND_DOWN -> NoticeText(
        title = res.getString(R.string.wind_down_notice_title),
        body = windDownBody(res, facts),
        action = res.getString(R.string.wind_down_turn_off_tonight),
    )
    DisplayState.RISKY_HOUR -> NoticeText(
        title = res.getString(R.string.usual_hours_gray_title),
        body = usualHoursBody(res, facts.decision),
        action = res.getString(R.string.usual_hours_turn_off_now),
    )
}

// Worded by what was applied, so the notice never claims a gray screen or quiet notifications that are not there.
private fun windDownBody(res: Resources, facts: NoticeFacts): String {
    val chosen = facts.windDown.format(clockFormat)
    val until = LocalTime.of(DetectionThresholds.USAGE_DAY_START_HOUR, 0).format(clockFormat)
    val body = when {
        facts.applied.gray && facts.applied.quiet -> R.string.wind_down_notice_gray_and_quiet
        facts.applied.gray -> R.string.wind_down_notice_gray
        else -> R.string.wind_down_notice_quiet
    }
    return res.getString(body, chosen, until)
}

private fun usualHoursBody(res: Resources, decision: Decision): String {
    val window = decision.window ?: return res.getString(R.string.usual_hours_gray)
    val until = LocalTime.of(window.endHourExclusive % 24, 0).format(clockFormat)
    return res.getString(R.string.usual_hours_gray_until, until)
}
