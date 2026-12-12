package com.example.wellness_phone.nudge

import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")

// Issue #1: every nudge says why it appeared, in supportive words, never shaming.
fun longSessionText(appName: String, sessionMinutes: Long) =
    "Ai petrecut ${minutesText(sessionMinutes)} pe $appName fără pauză."

fun overBudgetText(todayMinutes: Long, budgetMinutes: Long) =
    "Azi ai petrecut ${minutesText(todayMinutes)} pe aplicațiile alese, peste limita ta de ${minutesText(budgetMinutes)}."

fun windDownText(windDown: LocalTime) =
    "E trecut de ${windDown.format(clockFormat)}, ora la care ți-ai propus să încetinești."

fun riskyHourText(startHour: Int) =
    "De obicei, pe la ${LocalTime.of(startHour, 0).format(clockFormat)} timpul pe aplicațiile alese se lungește."

fun openedText(appName: String) = "Ai deschis $appName. Ia o clipă să alegi ce vrei să faci."

// Rotated so the screen does not become invisible from seeing the same words every time.
private val HEADLINES = listOf("O pauză scurtă?", "Un moment pentru tine", "Ce ai vrea să faci acum?")

fun nudgeHeadline(nudgeId: Long): String = HEADLINES[(nudgeId % HEADLINES.size).toInt()]

// Romanian puts "de" before 20 and above (but not 101-119, 201-219, ...): "5 minute", "24 de minute", "105 minute".
fun minutesText(minutes: Long): String {
    if (minutes == 1L) return "un minut"
    val lastTwoDigits = minutes % 100
    if (lastTwoDigits in 1..19 || minutes < 20) return "$minutes minute"
    return "$minutes de minute"
}
