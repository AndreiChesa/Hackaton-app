package com.example.wellness_phone

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.wellness_phone.monitor.MonitorStarter
import com.example.wellness_phone.monitor.MonitoringStatus
import com.example.wellness_phone.monitor.hasUsageAccess
import com.example.wellness_phone.monitor.monitoringStatus
import com.example.wellness_phone.monitor.startMonitorWhenReady
import com.example.wellness_phone.ui.onboarding.FinishProblem
import com.example.wellness_phone.ui.onboarding.OnboardingScreen
import com.example.wellness_phone.ui.onboarding.OnboardingViewModel
import com.example.wellness_phone.ui.onboarding.openSettingsScreen
import com.example.wellness_phone.ui.onboarding.PermissionKind
import com.example.wellness_phone.ui.onboarding.settingsIntentFor
import com.example.wellness_phone.ui.monitoring.MonitoringOffNotice
import com.example.wellness_phone.ui.theme.WellnessphoneTheme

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
                val onboardingDone = settings?.onboardingDone == true
                val status = rememberMonitoringStatus(onboardingDone)
                val monitorRetryOpen = onboardingState.finishProblem == FinishProblem.MONITOR_NOT_STARTED
                // Nothing is shown for the moment before the settings row is read.
                when (settings?.onboardingDone) {
                    null -> Unit
                    false -> OnboardingScreen(onboarding)
                    true -> if (monitorRetryOpen) OnboardingScreen(onboarding) else HomeScreen(status)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(status: MonitoringStatus) {
    val context = LocalContext.current
    // Dismissed for this app session only; it comes back after the app is restarted.
    var noticeDismissed by rememberSaveable { mutableStateOf(false) }
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            if (status == MonitoringStatus.OFF_NEEDS_ACCESS && !noticeDismissed) {
                MonitoringOffNotice(
                    onAllowAccess = {
                        settingsIntentFor(context, PermissionKind.USAGE_ACCESS)?.let { openSettingsScreen(context, it) }
                    },
                    onDismiss = { noticeDismissed = true },
                )
            }
            Greeting(name = "Android")
        }
    }
}

/**
 * Re-reads usage access every time the app comes back to the front, and starts the monitor once it is allowed.
 * The settings screen where the user grants access is the usual way back, so this is the late-grant path.
 */
@Composable
private fun rememberMonitoringStatus(onboardingDone: Boolean): MonitoringStatus {
    val context = LocalContext.current
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    val status = remember(onboardingDone, resumes) { currentMonitoringStatus(context, onboardingDone) }
    LaunchedEffect(status, resumes) {
        startMonitorWhenReady(status) { MonitorStarter.startIfReady(context, onboardingDone = true) }
    }
    return status
}

private fun currentMonitoringStatus(context: Context, onboardingDone: Boolean): MonitoringStatus =
    monitoringStatus(onboardingDone, hasUsageAccess(context))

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
