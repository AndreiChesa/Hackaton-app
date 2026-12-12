package com.example.wellness_phone.winddown

import java.time.LocalTime

data class NoticeText(val title: String, val body: String, val action: String)

fun windDownNoticeText(decision: Decision, windDown: LocalTime): NoticeText? {
    val window = decision.window
    return when (decision.state) {
        DisplayState.NONE -> null
        DisplayState.WIND_DOWN -> NoticeText(
            title = "Your quiet evening has started",
            body = "You picked $windDown for winding down: the screen is gray and notifications are quiet " +
                "until 04:00. Calls still come through.",
            action = "Turn off for tonight",
        )
        DisplayState.RISKY_HOUR -> NoticeText(
            title = "Gray screen for a little while",
            body = "This is usually when phone time stretches out, so the screen is gray" +
                (window?.let { " until ${LocalTime.of(it.endHourExclusive % 24, 0)}" } ?: "") +
                ". Notifications work as usual.",
            action = "Turn off now",
        )
    }
}
