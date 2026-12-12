package com.example.wellness_phone.winddown

import android.content.Intent
import android.content.res.Resources
import android.provider.Settings
import androidx.annotation.StringRes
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

/** What the status notice is about: a wind-down or gray hour that is on, or something the app could not switch off. */
sealed interface NoticeContent

data class NoticeFacts(val decision: Decision, val windDown: LocalTime, val applied: AppliedEffects) : NoticeContent

/** Left on after it should have ended because a permission went away; each has one fix in the phone's settings. */
enum class StillOn : NoticeContent { WIND_DOWN_RULE, USUAL_HOURS_RULE, GRAYSCALE }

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

// The usual-hours rule never quiets notifications; both rules gray the screen through their device effect.
fun ruleEffects(state: DisplayState): AppliedEffects = when (state) {
    DisplayState.NONE -> AppliedEffects.NOTHING
    DisplayState.WIND_DOWN -> AppliedEffects(gray = true, quiet = true)
    DisplayState.RISKY_HOUR -> AppliedEffects(gray = true, quiet = false)
}

fun stillOnFor(ruleState: DisplayState): StillOn? = when (ruleState) {
    DisplayState.NONE -> null
    DisplayState.WIND_DOWN -> StillOn.WIND_DOWN_RULE
    DisplayState.RISKY_HOUR -> StillOn.USUAL_HOURS_RULE
}

fun windDownNoticeText(res: Resources, content: NoticeContent): NoticeText? = when (content) {
    is NoticeFacts -> activeNoticeText(res, content)
    is StillOn -> NoticeText(
        title = res.getString(stillOnTitle(content)),
        body = res.getString(stillOnBody(content)),
        action = res.getString(stillOnAction(content)),
    )
}

@StringRes
private fun stillOnTitle(stillOn: StillOn): Int = when (stillOn) {
    StillOn.WIND_DOWN_RULE -> R.string.still_on_wind_down_title
    StillOn.USUAL_HOURS_RULE, StillOn.GRAYSCALE -> R.string.still_on_gray_title
}

@StringRes
fun stillOnBody(stillOn: StillOn): Int = when (stillOn) {
    StillOn.WIND_DOWN_RULE -> R.string.still_on_wind_down
    StillOn.USUAL_HOURS_RULE -> R.string.still_on_usual_hours
    StillOn.GRAYSCALE -> R.string.still_on_grayscale
}

@StringRes
fun stillOnAction(stillOn: StillOn): Int = when (stillOn) {
    StillOn.WIND_DOWN_RULE, StillOn.USUAL_HOURS_RULE -> R.string.still_on_allow_dnd
    StillOn.GRAYSCALE -> R.string.still_on_open_accessibility
}

/** The settings screen that holds the fix: Do Not Disturb access for a rule, color correction for the gray. */
fun stillOnFixIntent(stillOn: StillOn): Intent = when (stillOn) {
    StillOn.WIND_DOWN_RULE, StillOn.USUAL_HOURS_RULE -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    StillOn.GRAYSCALE -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
}

private fun activeNoticeText(res: Resources, facts: NoticeFacts): NoticeText? = when (facts.decision.state) {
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
