package com.example.wellness_phone.ui.streak

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.streak.StreakSummary

// For the Tasks header (#12). Shows nothing while the streak is switched off in Profile.
@Composable
fun StreakRoute(modifier: Modifier = Modifier) {
    val tracker = LocalContext.current.appContainer.streakTracker
    // Read again each time the app comes back to the front, so a week that ended meanwhile is not shown;
    // the last summary stays on screen meanwhile, so the card does not blink.
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    var summary by remember { mutableStateOf<StreakSummary?>(null) }
    LaunchedEffect(resumes) { tracker.observe().collect { summary = it } }
    summary?.let { StreakCard(it, modifier) }
}
