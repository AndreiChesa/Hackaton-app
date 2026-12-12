package com.example.wellness_phone.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.data.SettingsEntity
import com.example.wellness_phone.detection.RiskGrid
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import java.time.DayOfWeek

// Stateless: ProfileRoute loads and saves it, and opens the weekly review (#56) from it.
@Composable
fun ProfileScreen(
    settings: SettingsEntity,
    onSwitch: (Feature, Boolean) -> Unit,
    grid: RiskGrid,
    windows: List<RiskyWindow>,
    weeklyCheckInDone: Boolean,
    onOpenWeeklyReview: () -> Unit,
    onOpenInterests: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        ProfileSection(R.string.profile_features_title) { FeatureSwitches(settings, onSwitch) }
        ProfileSection(R.string.profile_grid_title) { RiskHeatGrid(grid, windows) }
        ProfileSection(R.string.profile_review_title) { WeeklyReviewEntry(weeklyCheckInDone, onOpenWeeklyReview) }
        ProfileSection(R.string.profile_interests_title) { InterestsEntry(onOpenInterests) }
    }
}

@Composable
private fun ProfileSection(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        content()
    }
}

@Composable
private fun WeeklyReviewEntry(done: Boolean, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.profile_review_text), style = MaterialTheme.typography.bodyMedium)
        val status = if (done) R.string.profile_review_done else R.string.profile_review_not_yet
        Text(stringResource(status), style = MaterialTheme.typography.titleSmall)
        Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (done) R.string.profile_review_see else R.string.profile_review_open))
        }
    }
}

@Composable
private fun InterestsEntry(onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.profile_interests_text), style = MaterialTheme.typography.bodyMedium)
        // The weekly review is the screen's one main (filled) action; this one is tonal.
        FilledTonalButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.profile_interests_open))
        }
    }
}

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun ProfileScreenPreview() {
    val grid = RiskGrid(
        mapOf(
            (DayOfWeek.MONDAY to 20) to 8.0,
            (DayOfWeek.MONDAY to 21) to 34.0,
            (DayOfWeek.MONDAY to 22) to 25.0,
            (DayOfWeek.WEDNESDAY to 13) to 6.0,
            (DayOfWeek.FRIDAY to 22) to 18.0,
            (DayOfWeek.FRIDAY to 23) to 40.0,
            (DayOfWeek.SATURDAY to 10) to 3.0,
        ),
    )
    WellnessphoneTheme {
        ProfileScreen(
            settings = SettingsEntity(installId = "preview"),
            onSwitch = { _, _ -> },
            grid = grid,
            windows = topRiskyWindows(grid),
            weeklyCheckInDone = false,
            onOpenWeeklyReview = {},
            onOpenInterests = {},
        )
    }
}
