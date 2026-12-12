package com.example.wellness_phone.streak

// What the streak card says, as data; the card turns it into text from resources (with plurals).
// Issue #16: a new series is a fresh start with the best streak as the target, never "lost", "broken" or "failed".
sealed interface StreakHeadline {
    data class FreshStart(val bestWeeks: Int) : StreakHeadline
    data class Running(val weeks: Int) : StreakHeadline
    data class NotStarted(val activeDaysNeeded: Int) : StreakHeadline
}

data class RepairNote(val activeDaysNeeded: Int, val currentWeeks: Int)

/** [bestWeeks] is 0 before the first streak: then only the active days are named. */
data class ProgressSoFar(val bestWeeks: Int, val totalActiveDays: Int)

fun streakHeadline(summary: StreakSummary): StreakHeadline = when {
    summary.isFreshStart -> StreakHeadline.FreshStart(summary.bestWeeks)
    summary.currentWeeks > 0 -> StreakHeadline.Running(summary.currentWeeks)
    else -> StreakHeadline.NotStarted(summary.thisWeekTarget)
}

// Only in a repair week that has not reached its target yet. A short week is put down to the week, not the person (#16).
fun repairNote(summary: StreakSummary): RepairNote? {
    if (summary.thisWeekTarget != StreakThresholds.ACTIVE_DAYS_TO_REPAIR) return null
    if (summary.thisWeekActiveDays >= summary.thisWeekTarget) return null
    return RepairNote(summary.thisWeekTarget, summary.currentWeeks)
}

fun progressSoFar(summary: StreakSummary): ProgressSoFar? {
    if (summary.totalActiveDays == 0) return null
    return ProgressSoFar(summary.bestWeeks, summary.totalActiveDays)
}
