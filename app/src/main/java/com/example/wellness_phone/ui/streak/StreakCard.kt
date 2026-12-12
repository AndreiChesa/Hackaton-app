package com.example.wellness_phone.ui.streak

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.streak.ProgressSoFar
import com.example.wellness_phone.streak.RepairNote
import com.example.wellness_phone.streak.StreakHeadline
import com.example.wellness_phone.streak.StreakSummary
import com.example.wellness_phone.streak.progressSoFar
import com.example.wellness_phone.streak.repairNote
import com.example.wellness_phone.streak.streakHeadline
import com.example.wellness_phone.ui.components.ThinProgressBar
import com.example.wellness_phone.ui.theme.Spacing
import com.example.wellness_phone.ui.theme.WellnessphoneTheme

// No card: a line, a thin bar with the week's count beside it, and one quiet note.
@Composable
fun StreakCard(summary: StreakSummary, modifier: Modifier = Modifier) {
    val weekProgress = (summary.thisWeekActiveDays.toFloat() / summary.thisWeekTarget).coerceAtMost(1f)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(headlineText(streakHeadline(summary)), style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            ThinProgressBar(weekProgress, Modifier.weight(1f))
            Text(thisWeekText(summary), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        noteText(summary)?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// The repair note matters more this week than the totals, so only one of them is shown.
@Composable
private fun noteText(summary: StreakSummary): String? {
    repairNote(summary)?.let { return repairText(it) }
    return progressSoFar(summary)?.let { progressText(it) }
}

@Composable
private fun weeksText(weeks: Int) = pluralStringResource(R.plurals.streak_weeks, weeks, weeks)

@Composable
private fun headlineText(headline: StreakHeadline): String = when (headline) {
    is StreakHeadline.FreshStart -> stringResource(R.string.streak_fresh_start, weeksText(headline.bestWeeks))
    is StreakHeadline.Running -> stringResource(R.string.streak_running, weeksText(headline.weeks))
    is StreakHeadline.NotStarted ->
        pluralStringResource(R.plurals.streak_not_started, headline.activeDaysNeeded, headline.activeDaysNeeded)
}

@Composable
private fun thisWeekText(summary: StreakSummary): String =
    pluralStringResource(R.plurals.streak_this_week, summary.thisWeekTarget, summary.thisWeekActiveDays, summary.thisWeekTarget)

@Composable
private fun repairText(note: RepairNote): String =
    pluralStringResource(R.plurals.streak_repair, note.activeDaysNeeded, note.activeDaysNeeded, weeksText(note.currentWeeks))

@Composable
private fun progressText(progress: ProgressSoFar): String {
    val days = pluralStringResource(R.plurals.streak_active_days_so_far, progress.totalActiveDays, progress.totalActiveDays)
    if (progress.bestWeeks == 0) return days
    return stringResource(R.string.streak_best_and_total, weeksText(progress.bestWeeks), days)
}

// A running streak (the demo data's state), a repair week and a fresh start.
@Preview(showBackground = true)
@Composable
private fun StreakCardPreview() {
    WellnessphoneTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StreakCard(StreakSummary(4, 4, 23, 3, 5, isFreshStart = false, finishedWeeks = emptyList()))
            StreakCard(StreakSummary(4, 4, 22, 2, 6, isFreshStart = false, finishedWeeks = emptyList()))
            StreakCard(StreakSummary(0, 6, 40, 1, 5, isFreshStart = true, finishedWeeks = emptyList()))
        }
    }
}
