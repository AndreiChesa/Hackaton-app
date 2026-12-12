package com.example.wellness_phone.nudge

import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")

// Issue #1: every nudge says why it appeared, in supportive words, never shaming.
fun longSessionText(appName: String, sessionMinutes: Long) =
    "You've spent ${minutesText(sessionMinutes)} on $appName without a break."

fun overBudgetText(todayMinutes: Long, budgetMinutes: Long) =
    "Today you've spent ${minutesText(todayMinutes)} on your chosen apps, over your limit of ${minutesText(budgetMinutes)}."

fun windDownText(windDown: LocalTime) =
    "It's past ${windDown.format(clockFormat)}, the time you planned to start slowing down."

fun riskyHourText(startHour: Int) =
    "Around ${LocalTime.of(startHour, 0).format(clockFormat)}, time on your chosen apps usually stretches out."

fun openedText(appName: String) = "You opened $appName. Take a moment to choose what you want to do."

// Rotated so the screen does not become invisible from seeing the same words every time.
private val HEADLINES = listOf("A short break?", "A moment for you", "What would you like to do now?")

fun nudgeHeadline(nudgeId: Long): String = HEADLINES[(nudgeId % HEADLINES.size).toInt()]

fun minutesText(minutes: Long): String = if (minutes == 1L) "1 minute" else "$minutes minutes"
