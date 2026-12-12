package com.example.wellness_phone

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.wellness_phone.monitor.MonitorStarter
import com.example.wellness_phone.monitor.MonitoringStatus
import com.example.wellness_phone.monitor.hasUsageAccess
import com.example.wellness_phone.monitor.monitoringStatus
import com.example.wellness_phone.monitor.startMonitorWhenReady
import com.example.wellness_phone.ui.demo.DemoDataBadge
import com.example.wellness_phone.ui.demo.demoBadgeText
import com.example.wellness_phone.ui.monitoring.MonitoringOffNotice
import com.example.wellness_phone.ui.onboarding.FinishProblem
import com.example.wellness_phone.ui.onboarding.OnboardingScreen
import com.example.wellness_phone.ui.onboarding.OnboardingViewModel
import com.example.wellness_phone.ui.onboarding.PermissionKind
import com.example.wellness_phone.ui.onboarding.openSettingsScreen
import com.example.wellness_phone.ui.onboarding.settingsIntentFor
import com.example.wellness_phone.ui.screens.MainScreen
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import com.example.wellness_phone.viewmodel.MainViewModel

private const val TAG = "MainActivity"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Bar icons follow the system light or dark setting, like the app's theme.
        enableEdgeToEdge()
        val settingsFlow = appContainer.settingsRepository.observeSettings()
        val demoMode = appContainer.demoMode
        val onboarding = ViewModelProvider(this, OnboardingViewModel.factory(this))[OnboardingViewModel::class.java]
        // A recreated activity (rotation) already shows the tab it was asked for.
        if (savedInstanceState == null) handleLaunch(intent)
        setContent {
            WellnessphoneTheme {
                val settings by settingsFlow.collectAsState(initial = null)
                val demoDataLoaded by demoMode.isDemoDataLoaded.collectAsState()
                val timeTravelling by demoMode.isTimeTravelling.collectAsState()
                val onboardingState by onboarding.state.collectAsState()
                // Onboarding stays on screen after it is saved while the monitor start can still be retried.
                val monitorRetryOpen = onboardingState.finishProblem == FinishProblem.MONITOR_NOT_STARTED
                // While onboarding offers its own retry, the resume start stays out of the way (#53).
                val status = rememberMonitoringStatus(settings?.onboardingDone == true && !monitorRetryOpen)
                when (settings?.onboardingDone) {
                    null -> LoadingScreen()
                    false -> OnboardingScreen(onboarding)
                    true -> if (monitorRetryOpen) OnboardingScreen(onboarding) else HomeScreen(status, demoBadgeText(demoDataLoaded, timeTravelling))
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunch(intent)
    }

    // The same MainViewModel instance MainScreen gets from viewModel(), as both are scoped to this activity.
    private fun handleLaunch(intent: Intent) {
        AppLaunch.notificationToDismiss(intent)?.let { NotificationManagerCompat.from(this).cancel(it) }
        val mainViewModel = ViewModelProvider(this)[MainViewModel::class.java]
        AppLaunch.taskToFocus(intent)?.let(mainViewModel::focusTask)
        val tab = AppLaunch.tabFrom(intent) ?: return
        mainViewModel.showTabFromIntent(tab)
    }
}

@Composable
private fun LoadingScreen() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun HomeScreen(status: MonitoringStatus, @StringRes demoBadge: Int?) {
    val context = LocalContext.current
    // Dismissed for this app session only; it comes back after the app is restarted.
    var noticeDismissed by rememberSaveable { mutableStateOf(false) }
    val showNotice = status == MonitoringStatus.OFF_NEEDS_ACCESS && !noticeDismissed
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            if (showNotice) {
                MonitoringOffNotice(
                    onAllowAccess = {
                        settingsIntentFor(context, PermissionKind.USAGE_ACCESS)?.let { openSettingsScreen(context, it) }
                    },
                    onDismiss = { noticeDismissed = true },
                    modifier = Modifier.statusBarsPadding(),
                )
            }
            // The notice above already keeps clear of the status bar.
            demoBadge?.let { DemoDataBadge(it, if (showNotice) Modifier else Modifier.statusBarsPadding()) }
            // The lines above already leave room for the status bar, so the tabs below don't leave it a second time.
            val statusBarTaken = showNotice || demoBadge != null
            Box(if (statusBarTaken) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier) { MainScreen() }
        }
    }
}

/**
 * Re-reads usage access every time the app comes back to the front, and starts the monitor once it is allowed.
 * The settings screen where the user grants access is the usual way back, so this is the late-grant path.
 */
@Composable
private fun rememberMonitoringStatus(setUp: Boolean): MonitoringStatus {
    val context = LocalContext.current
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    val status = remember(setUp, resumes) { currentMonitoringStatus(context, setUp) }
    LaunchedEffect(status, resumes) {
        startMonitorWhenReady(status) { startMonitorSafely(context) }
    }
    return status
}

// A failed start must not crash the app: the next resume tries again, as onboarding's own retry does.
private fun startMonitorSafely(context: Context) {
    try {
        MonitorStarter.startIfReady(context, onboardingDone = true)
    } catch (failed: RuntimeException) {
        Log.w(TAG, "Monitor not started on resume", failed)
    }
}

private fun currentMonitoringStatus(context: Context, setUp: Boolean): MonitoringStatus =
    monitoringStatus(setUp, hasUsageAccess(context))
