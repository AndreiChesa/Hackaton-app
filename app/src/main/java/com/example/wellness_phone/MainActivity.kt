package com.example.wellness_phone

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.example.wellness_phone.ui.onboarding.FinishProblem
import com.example.wellness_phone.ui.onboarding.OnboardingScreen
import com.example.wellness_phone.ui.onboarding.OnboardingViewModel
import com.example.wellness_phone.ui.screens.MainScreen
import com.example.wellness_phone.ui.theme.WellnessphoneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is dark everywhere (map, tabs), so the system bars always use light icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val settingsFlow = appContainer.settingsRepository.observeSettings()
        val onboarding = ViewModelProvider(this, OnboardingViewModel.factory(this))[OnboardingViewModel::class.java]
        setContent {
            WellnessphoneTheme(darkTheme = true) {
                val settings by settingsFlow.collectAsState(initial = null)
                val onboardingState by onboarding.state.collectAsState()
                // Onboarding stays on screen after it is saved while the monitor start can still be retried.
                val monitorRetryOpen = onboardingState.finishProblem == FinishProblem.MONITOR_NOT_STARTED
                // Nothing is shown for the moment before the settings row is read.
                when (settings?.onboardingDone) {
                    null -> Unit
                    false -> OnboardingScreen(onboarding)
                    true -> if (monitorRetryOpen) OnboardingScreen(onboarding) else MainScreen()
                }
            }
        }
    }
}
