package com.example.wellness_phone.nudge

import android.content.res.Resources
import com.example.wellness_phone.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")

// Issue #1: every pause screen says why it appeared, in supportive words, never shaming.
fun longSessionText(res: Resources, appName: String, sessionMinutes: Long): String {
    val minutes = sessionMinutes.toInt()
    return res.getQuantityString(R.plurals.pause_long_session_text, minutes, minutes, appName)
}

fun windDownText(res: Resources, windDown: LocalTime): String =
    res.getString(R.string.pause_wind_down_text, windDown.format(clockFormat))

fun riskyHourText(res: Resources, startHour: Int): String =
    res.getString(R.string.pause_usual_hour_text, LocalTime.of(startHour, 0).format(clockFormat))

fun openedText(res: Resources, appName: String): String = res.getString(R.string.pause_opened_text, appName)

// Rotated so the screen does not become invisible from seeing the same words every time.
fun nudgeHeadline(res: Resources, nudgeId: Long): String {
    val headlines = res.getStringArray(R.array.pause_headlines)
    return headlines[(nudgeId % headlines.size).toInt()]
}
