package com.example.wellness_phone.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wellness_phone.ui.screens.MainScreen
import com.example.wellness_phone.ui.screens.PreferencesScreen
import com.example.wellness_phone.ui.theme.MapBackground
import com.example.wellness_phone.viewmodel.AppViewModel
import com.example.wellness_phone.viewmodel.PreferencesMode
import com.example.wellness_phone.viewmodel.StartDestination

private const val TRANSITION_MS = 300

/** Top-level routing between first-run Onboarding and the main 3-tab screen. */
@Composable
fun AppNavHost(appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory)) {
    val startDestination by appViewModel.startDestination.collectAsStateWithLifecycle()

    Crossfade(
        targetState = startDestination,
        animationSpec = tween(TRANSITION_MS),
        label = "appRoot",
        modifier = Modifier
            .fillMaxSize()
            .background(MapBackground),
    ) { destination ->
        when (destination) {
            null -> Box(Modifier.fillMaxSize().background(MapBackground))
            StartDestination.ONBOARDING -> PreferencesScreen(mode = PreferencesMode.ONBOARDING)
            StartDestination.MAIN -> MainScreen()
        }
    }
}
