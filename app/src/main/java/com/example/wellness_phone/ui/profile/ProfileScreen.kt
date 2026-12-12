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
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.detection.RiskGrid
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import java.time.DayOfWeek
import java.time.LocalTime

private val SCREEN_PADDING = 24.dp
private val SECTION_GAP = 40.dp
private val WIND_DOWN_FEATURES = listOf(Feature.WIND_DOWN, Feature.RISKY_GRAYSCALE)
private val PAUSE_FEATURES = listOf(Feature.PAUSE_SCREEN, Feature.HEADS_UP)

// Stateless: ProfileRoute loads and saves it, and opens the weekly review (#56) from it.
// The order tells the app's story: the learned hours, the evening wind-down, the pause; then the rest.
@Composable
fun ProfileScreen(
    settings: SettingsEntity,
    onSwitch: (Feature, Boolean) -> Unit,
    grid: RiskGrid,
    windows: List<RiskyWindow>,
    windDownTime: LocalTime?,
    weeklyCheckInDone: Boolean,
    onOpenWeeklyReview: () -> Unit,
    onOpenInterests: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(SCREEN_PADDING),
        verticalArrangement = Arrangement.spacedBy(SECTION_GAP),
    ) {
        ProfileSection(R.string.profile_grid_title, why = R.string.profile_grid_why) { RiskHeatGrid(grid, windows) }
        ProfileSection(R.string.profile_wind_down_title, why = R.string.profile_wind_down_why) {
            windDownTime?.let { WindDownTime(it) }
            FeatureSwitches(settings, WIND_DOWN_FEATURES, onSwitch)
        }
        ProfileSection(R.string.profile_pause_title, why = R.string.profile_pause_why) {
            FeatureSwitches(settings, PAUSE_FEATURES, onSwitch)
        }
        FeatureSwitches(settings, listOf(Feature.STREAK), onSwitch)
        ProfileSection(R.string.profile_review_title) { WeeklyReviewEntry(weeklyCheckInDone, onOpenWeeklyReview) }
        ProfileSection(R.string.profile_interests_title) { InterestsEntry(onOpenInterests) }
    }
}

@Composable
private fun ProfileSection(@StringRes title: Int, @StringRes why: Int? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        why?.let {
            Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

@Composable
private fun WindDownTime(time: LocalTime) {
    Text(stringResource(R.string.profile_wind_down_time, time.format(CLOCK_TIME_FORMAT)), style = MaterialTheme.typography.titleSmall)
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

@Preview(showBackground = true, heightDp = 1800)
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
            windDownTime = LocalTime.of(22, 30),
            weeklyCheckInDone = false,
            onOpenWeeklyReview = {},
            onOpenInterests = {},
        )
    }
}
