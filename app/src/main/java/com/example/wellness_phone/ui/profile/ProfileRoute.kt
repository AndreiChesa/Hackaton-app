package com.example.wellness_phone.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.backend.weekStartOf
import com.example.wellness_phone.data.StreakRepository
import com.example.wellness_phone.data.WeeklyCheckInEntity
import com.example.wellness_phone.detection.RiskGrid
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

// Writes run in the app scope, like the pause screen's, so they finish even if the tab is left right after a tap.
@Composable
fun ProfileRoute(modifier: Modifier = Modifier) {
    val container = LocalContext.current.appContainer
    val weekStart = remember { weekStartOf(container.clock.instant(), container.clock.zone) }
    val settingsFlow = remember { container.settingsRepository.observeSettings() }
    val checkInFlow = remember {
        container.streakRepository.observeCheckIns().map { checkIns -> checkIns.firstOrNull { it.weekStart == weekStart.toString() } }
    }
    val settings by settingsFlow.collectAsState(initial = null)
    val checkIn by checkInFlow.collectAsState(initial = null)
    val loadedSettings = settings ?: return
    ProfileScreen(
        settings = loadedSettings,
        onSwitch = { feature, on ->
            container.appScope.launch { container.settingsRepository.updateSettings { it.withFeature(feature, on) } }
        },
        // Empty until detection shares one grid builder with the pause screen and heads-up (asked on #18).
        grid = RiskGrid(),
        windows = emptyList(),
        savedCheckIn = checkInAnswers(checkIn),
        onSaveCheckIn = { answers ->
            container.appScope.launch { saveCheckInAnswers(container.streakRepository, weekStart, answers) }
        },
        modifier = modifier,
    )
}

fun checkInAnswers(checkIn: WeeklyCheckInEntity?): Map<CheckInQuestion, Int> {
    if (checkIn == null) return emptyMap()
    return mapOf(
        CheckInQuestion.FELT_CONTROL to checkIn.feltControl,
        CheckInQuestion.FOCUS to checkIn.focus,
        CheckInQuestion.NIGHTS_SLEEP_DELAYED to checkIn.nightsSleepDelayed,
        CheckInQuestion.WEEK_MOOD to checkIn.weekMood,
        CheckInQuestion.OFFLINE_SATISFACTION to checkIn.offlineSatisfaction,
    )
}

// The if-then plan is not edited here, so saving the answers again keeps the plan already stored for the week.
suspend fun saveCheckInAnswers(streak: StreakRepository, weekStart: LocalDate, answers: Map<CheckInQuestion, Int>) {
    streak.saveCheckIn(
        weekStart = weekStart,
        feltControl = answers.getValue(CheckInQuestion.FELT_CONTROL),
        focus = answers.getValue(CheckInQuestion.FOCUS),
        nightsSleepDelayed = answers.getValue(CheckInQuestion.NIGHTS_SLEEP_DELAYED),
        weekMood = answers.getValue(CheckInQuestion.WEEK_MOOD),
        offlineSatisfaction = answers.getValue(CheckInQuestion.OFFLINE_SATISFACTION),
        ifThenPlan = streak.checkIn(weekStart)?.ifThenPlan,
    )
}
