package com.example.wellness_phone.ui.streak

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.streak.StreakSummary
import com.example.wellness_phone.streak.progressSoFarText
import com.example.wellness_phone.streak.repairText
import com.example.wellness_phone.streak.streakHeadline
import com.example.wellness_phone.streak.thisWeekText
import com.example.wellness_phone.ui.theme.WellnessphoneTheme

@Composable
fun StreakCard(summary: StreakSummary, modifier: Modifier = Modifier) {
    val weekProgress = (summary.thisWeekActiveDays.toFloat() / summary.thisWeekTarget).coerceAtMost(1f)
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(streakHeadline(summary), style = MaterialTheme.typography.titleMedium)
            Text(thisWeekText(summary), style = MaterialTheme.typography.bodyLarge)
            // The default track is too close to the card colour in the light theme.
            LinearProgressIndicator(
                progress = { weekProgress },
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            repairText(summary)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            progressSoFarText(summary)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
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
