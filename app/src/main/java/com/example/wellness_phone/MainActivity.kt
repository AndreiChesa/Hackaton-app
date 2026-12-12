package com.example.wellness_phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.ui.onboarding.FinishProblem
import com.example.wellness_phone.ui.onboarding.OnboardingScreen
import com.example.wellness_phone.ui.onboarding.OnboardingViewModel
import com.example.wellness_phone.ui.theme.DuskHeader
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import com.example.wellness_phone.winddown.duskHourWindDownOrNull
import java.time.LocalTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = appContainer.settingsRepository.observeSettings()
        val onboarding = ViewModelProvider(this, OnboardingViewModel.factory(this))[OnboardingViewModel::class.java]
        setContent {
            WellnessphoneTheme {
                val settings by settingsFlow.collectAsState(initial = null)
                val onboardingState by onboarding.state.collectAsState()
                // Onboarding stays on screen after it is saved while the monitor start can still be retried.
                val monitorRetryOpen = onboardingState.finishProblem == FinishProblem.MONITOR_NOT_STARTED
                // Nothing is shown for the moment before the settings row is read.
                when (settings?.onboardingDone) {
                    null -> Unit
                    false -> OnboardingScreen(onboarding)
                    true -> if (monitorRetryOpen) OnboardingScreen(onboarding) else HomeScreen()
                }
            }
        }
    }
}

private val HOME_PADDING = 16.dp

@Composable
private fun HomeScreen() {
    val container = LocalContext.current.appContainer
    val duskWindDown by produceState<LocalTime?>(null) { value = duskHourWindDownOrNull(container) }
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).padding(HOME_PADDING),
            verticalArrangement = Arrangement.spacedBy(HOME_PADDING),
        ) {
            duskWindDown?.let { DuskHeader(stringResource(R.string.dusk_hour_header, it.format(CLOCK_TIME_FORMAT))) }
            Greeting(name = "Android")
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    WellnessphoneTheme {
        Greeting("Android")
    }
}
