package com.example.wellness_phone.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.detection.RiskGrid
import com.example.wellness_phone.ui.review.WeeklyReviewScreen
import kotlinx.coroutines.launch

// Writes run in the app scope, like the pause screen's, so they finish even if the tab is left right after a tap.
@Composable
fun ProfileRoute(modifier: Modifier = Modifier) {
    var showWeeklyReview by rememberSaveable { mutableStateOf(false) }
    if (showWeeklyReview) {
        BackHandler { showWeeklyReview = false }
        WeeklyReviewScreen(onDone = { showWeeklyReview = false })
        return
    }
    val container = LocalContext.current.appContainer
    val settingsFlow = remember { container.settingsRepository.observeSettings() }
    val settings by settingsFlow.collectAsState(initial = null)
    val loadedSettings = settings ?: return
    ProfileScreen(
        settings = loadedSettings,
        onSwitch = { feature, on ->
            container.appScope.launch { container.settingsRepository.updateSettings { it.withFeature(feature, on) } }
        },
        // Empty until the shared LearnedRiskyWindows gives the grid as well as the windows.
        grid = RiskGrid(),
        windows = emptyList(),
        onOpenWeeklyReview = { showWeeklyReview = true },
        modifier = modifier,
    )
}
