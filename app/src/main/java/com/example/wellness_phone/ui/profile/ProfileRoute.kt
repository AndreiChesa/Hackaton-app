package com.example.wellness_phone.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.backend.weekStartOf
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.WeeklyCheckInEntity
import com.example.wellness_phone.detection.RiskGrid
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.ui.review.WeeklyReviewScreen
import com.example.wellness_phone.ui.screens.PreferencesScreen
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

// Writes run in the app scope, like the pause screen's, so they finish even if the tab is left right after a tap.
// isActive: the tab shell keeps hidden tabs composed, so Back is only taken while Profile is the shown tab.
@Composable
fun ProfileRoute(modifier: Modifier = Modifier, isActive: Boolean = true) {
    var showWeeklyReview by rememberSaveable { mutableStateOf(false) }
    var showInterests by rememberSaveable { mutableStateOf(false) }
    if (showWeeklyReview) {
        BackHandler(enabled = isActive) { showWeeklyReview = false }
        WeeklyReviewScreen(onDone = { showWeeklyReview = false })
        return
    }
    if (showInterests) {
        BackHandler(enabled = isActive) { showInterests = false }
        PreferencesScreen(onSaved = { showInterests = false })
        return
    }
    val container = LocalContext.current.appContainer
    // The same week the review screen saves the check-in for.
    val weekStart = remember { weekStartOf(container.clock.instant(), container.clock.zone) }
    val settingsFlow = remember { container.settingsRepository.observeSettings() }
    val checkInDoneFlow = remember { container.streakRepository.observeCheckIns().map { isCheckInDone(it, weekStart) } }
    val settings by settingsFlow.collectAsState(initial = null)
    val checkInDone by checkInDoneFlow.collectAsState(initial = false)
    val grid by produceState<RiskGrid?>(null) { value = container.learnedRiskyWindows.grid() }
    val windDownTime by produceState<LocalTime?>(null) { value = container.nudgeSettings.current().windDown }
    val loadedSettings = settings ?: return
    val loadedGrid = grid ?: return
    ProfileScreen(
        settings = loadedSettings,
        onSwitch = { feature, on -> container.appScope.launch { saveSwitch(container.settingsRepository, feature, on) } },
        grid = loadedGrid,
        windows = remember(loadedGrid) { topRiskyWindows(loadedGrid) },
        windDownTime = windDownTime,
        weeklyCheckInDone = checkInDone,
        onOpenWeeklyReview = { showWeeklyReview = true },
        onOpenInterests = { showInterests = true },
        modifier = modifier,
    )
}

fun isCheckInDone(checkIns: List<WeeklyCheckInEntity>, weekStart: LocalDate): Boolean =
    checkIns.any { it.weekStart == weekStart.toString() }

suspend fun saveSwitch(settings: SettingsRepository, feature: Feature, on: Boolean) {
    settings.updateSettings { it.withFeature(feature, on) }
}
