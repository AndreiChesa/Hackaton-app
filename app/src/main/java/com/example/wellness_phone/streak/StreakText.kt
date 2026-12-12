package com.example.wellness_phone.streak

// Issue #16: a new series is a fresh start with the best streak as the target, never "lost", "broken" or "failed".
fun weekProgressText(activeDays: Int, target: Int) = "$activeDays of $target days"

fun freshStartText(bestWeeks: Int) = "Week 1 of a new streak. Your best: ${weeksText(bestWeeks)}"

fun weeksText(weeks: Int): String = if (weeks == 1) "1 week" else "$weeks weeks"
