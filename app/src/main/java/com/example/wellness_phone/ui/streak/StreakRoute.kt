package com.example.wellness_phone.ui.streak

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.wellness_phone.appContainer

// For the Tasks header (#12). Shows nothing while the streak is switched off in Profile.
@Composable
fun StreakRoute(modifier: Modifier = Modifier) {
    val tracker = LocalContext.current.appContainer.streakTracker
    val summaryFlow = remember { tracker.observe() }
    val summary by summaryFlow.collectAsState(initial = null)
    summary?.let { StreakCard(it, modifier) }
}
