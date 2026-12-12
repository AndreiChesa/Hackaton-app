package com.example.wellness_phone.streak

// Issue #16: a new series is a fresh start with the best streak as the target, never "lost", "broken" or "failed".
fun weekProgressText(activeDays: Int, target: Int) = "$activeDays of $target days"

fun freshStartText(bestWeeks: Int) = "Week 1 of a new streak. Your best: ${weeksText(bestWeeks)}"

fun weeksText(weeks: Int): String = if (weeks == 1) "1 week" else "$weeks weeks"

fun streakHeadline(summary: StreakSummary): String = when {
    summary.isFreshStart -> freshStartText(summary.bestWeeks)
    summary.currentWeeks > 0 -> "Streak: ${weeksText(summary.currentWeeks)}"
    else -> "A week with ${summary.thisWeekTarget} active days starts your streak."
}

fun thisWeekText(summary: StreakSummary) = "This week: ${weekProgressText(summary.thisWeekActiveDays, summary.thisWeekTarget)}"

// Only in a repair week that has not reached its target yet. A short week is put down to the week, not the person (#16).
fun repairText(summary: StreakSummary): String? {
    if (summary.thisWeekTarget != StreakThresholds.ACTIVE_DAYS_TO_REPAIR) return null
    if (summary.thisWeekActiveDays >= summary.thisWeekTarget) return null
    return "Last week had fewer active days. With ${summary.thisWeekTarget} this week, " +
        "your streak of ${weeksText(summary.currentWeeks)} keeps going."
}

fun progressSoFarText(summary: StreakSummary): String? = when {
    summary.totalActiveDays == 0 -> null
    summary.bestWeeks == 0 -> "${activeDaysText(summary.totalActiveDays)} so far"
    else -> "Best streak: ${weeksText(summary.bestWeeks)} · ${activeDaysText(summary.totalActiveDays)} so far"
}

private fun activeDaysText(days: Int): String = if (days == 1) "1 active day" else "$days active days"
