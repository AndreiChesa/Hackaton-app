package com.example.wellness_phone.spike

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.monitor.MonitorStarter
import com.example.wellness_phone.ui.profile.ProfileRoute
import com.example.wellness_phone.ui.review.WeeklyReviewScreen
import com.example.wellness_phone.winddown.DisplayState
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun SpikeScreen(refreshCount: Int, onRefresh: () -> Unit) {
    var showWeeklyReview by rememberSaveable { mutableStateOf(false) }
    // Profile opens from here until the tabs (#37) host it.
    var showProfile by rememberSaveable { mutableStateOf(false) }
    if (showWeeklyReview) {
        BackHandler { showWeeklyReview = false }
        WeeklyReviewScreen(onDone = { showWeeklyReview = false })
        return
    }
    if (showProfile) {
        BackHandler { showProfile = false }
        ProfileRoute(Modifier.safeDrawingPadding())
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("A0 spike (debug only)", style = MaterialTheme.typography.headlineSmall)
        UsageAccessCard(refreshCount, onRefresh)
        OverlayCard(refreshCount, onRefresh)
        GrayscaleCard(refreshCount, onRefresh)
        ServiceCard(refreshCount, onRefresh)
        MonitorCard(refreshCount, onRefresh)
        DemoCard(refreshCount, onRefresh)
        WindDownCard(refreshCount, onRefresh)
        SpikeCard("8. Weekly review (#18)", "Check-in, review and if-then plan for this week (demo clock).") {
            SpikeButton("Weekly review") { showWeeklyReview = true }
        }
        SpikeCard("9. Profile (#18)", "Feature switches, usual hours and the weekly check-in.") {
            SpikeButton("Profile") { showProfile = true }
        }
    }
}

@Composable
private fun UsageAccessCard(refreshCount: Int, onRefresh: () -> Unit) {
    val context = LocalContext.current
    var queryResult by remember { mutableStateOf("") }
    val status = remember(refreshCount) { "Usage access granted: ${hasUsageAccess(context)}" }
    SpikeCard("1. Usage access", status) {
        Text("If the toggle is blocked: App info, three-dot menu, Allow restricted settings.")
        Text("Open another app first, lock and unlock, come back and tap Query, all within 60 s.")
        SpikeButton("Open usage access settings") { openSettings(context, Settings.ACTION_USAGE_ACCESS_SETTINGS) }
        SpikeButton("Query last 60 s") {
            queryResult = queryLastMinute(context)
            onRefresh()
        }
        if (queryResult.isNotEmpty()) Text(queryResult)
    }
}

@Composable
private fun OverlayCard(refreshCount: Int, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onRefresh() }
    val status = remember(refreshCount) {
        "Draw over other apps granted: ${canDrawOverlays(context)}\n" +
            "Notifications allowed: ${NotificationManagerCompat.from(context).areNotificationsEnabled()}\n" +
            "canUseFullScreenIntent: ${canUseFullScreenIntent(context)}"
    }
    SpikeCard("2. Overlay launch", status) {
        Text("Tap a launch button, then switch to another app within 10 s. For the full-screen notification, lock the phone within 10 s instead.")
        SpikeButton("Open overlay permission") {
            openSettings(context, Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri(context))
        }
        SpikeButton("Launch overlay in 10 s") {
            SpikeService.start(context, SpikeService.ACTION_LAUNCH_OVERLAY)
            onRefresh()
        }
        SpikeButton("Variant: small overlay window, then launch, in 10 s") {
            SpikeService.start(context, SpikeService.ACTION_LAUNCH_OVERLAY_WITH_WINDOW)
            onRefresh()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SpikeButton("Allow notifications") {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            SpikeButton("Full-screen intent permission") {
                openSettings(context, Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri(context))
            }
        }
        SpikeButton("Fallback: full-screen notification in 10 s (lock the phone)") {
            SpikeService.start(context, SpikeService.ACTION_FULL_SCREEN_NOTIFICATION)
            onRefresh()
        }
    }
}

@Composable
private fun GrayscaleCard(refreshCount: Int, onRefresh: () -> Unit) {
    val context = LocalContext.current
    var lastResult by remember { mutableStateOf("") }
    val status = remember(refreshCount) {
        "API ${Build.VERSION.SDK_INT}, Do Not Disturb access: ${hasPolicyAccess(context)}\n" +
            "WRITE_SECURE_SETTINGS: ${hasWriteSecureSettings(context)}, color correction on: ${daltonizerEnabled(context)}"
    }
    SpikeCard("3. Grayscale", status) {
        SpikeButton("Open Do Not Disturb access") {
            openSettings(context, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        }
        SpikeButton("Zen rule grayscale ON (API 35)") { lastResult = setZenRuleGrayscale(context, true) }
        SpikeButton("Zen rule grayscale OFF") { lastResult = setZenRuleGrayscale(context, false) }
        SpikeButton("Fallback: color correction ON") {
            lastResult = setDaltonizerGrayscale(context, true)
            onRefresh()
        }
        SpikeButton("Fallback: color correction OFF") {
            lastResult = setDaltonizerGrayscale(context, false)
            onRefresh()
        }
        if (lastResult.isNotEmpty()) Text(lastResult)
    }
}

@Composable
private fun ServiceCard(refreshCount: Int, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onRefresh() }
    val status = remember(refreshCount) {
        "Notifications allowed: ${NotificationManagerCompat.from(context).areNotificationsEnabled()}\n" +
            "Battery optimisation ignored: ${isIgnoringBatteryOptimizations(context)}\n\n" +
            SpikeLog.summary(context) + "\n\nProcess exits:\n" + recentExitReasons(context)
    }
    SpikeCard("4. Service survival", status) {
        SpikeButton("Allow notifications") {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        SpikeButton("Request battery optimisation exemption") {
            openSettings(context, Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri(context))
        }
        SpikeButton("Start service") {
            SpikeService.start(context, SpikeService.ACTION_START)
            onRefresh()
        }
        SpikeButton("Stop service") {
            SpikeService.stop(context)
            onRefresh()
        }
        SpikeButton("Refresh") { onRefresh() }
        SpikeButton("Clear log") {
            SpikeLog.clear(context)
            onRefresh()
        }
    }
}

@Composable
private fun MonitorCard(refreshCount: Int, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lastResult by remember { mutableStateOf("") }
    val status = remember(refreshCount) {
        "Can start: ${MonitorStarter.canStart(context, onboardingDone = true)}\n" +
            "Current foreground package: ${context.appContainer.currentForegroundPackage.value}"
    }
    SpikeCard("5. Usage monitor (A4)", status) {
        Text("Onboarding starts the monitor when it finishes. These buttons start and stop it by hand.")
        SpikeButton("Start monitor") {
            lastResult = "Started: ${MonitorStarter.startIfReady(context, onboardingDone = true)}"
            onRefresh()
        }
        SpikeButton("Stop monitor") {
            MonitorStarter.stop(context)
            onRefresh()
        }
        Text("Test nudge: needs the monitor and overlay permission. Switch to any app within 10 s.")
        SpikeButton("Test nudge in 10 s") {
            fireTestNudgeSoon(context)
            lastResult = "Test nudge scheduled"
        }
        SpikeButton("Test heads-up") {
            scope.launch {
                val container = context.appContainer
                val shown = container.headsUp.showNowForDebug()
                lastResult = if (shown) "Heads-up sent" else "No risky window in the last 28 days"
            }
        }
        if (lastResult.isNotEmpty()) Text(lastResult)
    }
}

// The platform date and time dialogs, one after the other: no extra dependency for a debug-only control.
private fun pickDateTime(context: Context, start: LocalDateTime, onPicked: (LocalDateTime) -> Unit) {
    DatePickerDialog(context, { _, year, month, day ->
        TimePickerDialog(context, { _, hour, minute ->
            onPicked(LocalDateTime.of(year, month + 1, day, hour, minute))
        }, start.hour, start.minute, true).show()
    }, start.year, start.monthValue - 1, start.dayOfMonth).show()
}

@Composable
private fun DemoCard(refreshCount: Int, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val demo = container.demoMode
    val scope = rememberCoroutineScope()
    var lastResult by remember { mutableStateOf("") }
    val dataLoaded by demo.isDemoDataLoaded.collectAsState()
    val travelling by demo.isTimeTravelling.collectAsState()
    val now = remember(refreshCount, travelling) { LocalDateTime.now(container.clock).truncatedTo(ChronoUnit.MINUTES) }
    val status = "Demo data loaded: $dataLoaded\n${timeTravelStatus(travelling)}\nClock: $now"
    fun runAndRefresh(action: suspend () -> String) {
        scope.launch {
            lastResult = action()
            onRefresh()
        }
    }
    SpikeCard("6. Demo mode (#20)", status) {
        SpikeButton("Load demo data (usage, tasks, streak)") { runAndRefresh { demo.loadDemoData(); "Demo data loaded" } }
        // Both also drop what was written at a moved-ahead clock, so the phone is as it was before demo mode.
        val forgetFutureState: suspend () -> Unit = {
            val realNow = container.movableClock.realInstant()
            removeRowsDatedAfter(container.database, realNow)
            container.windDown.forgetEndsAfter(realNow)
        }
        SpikeButton("Clear demo data") { runAndRefresh { demo.clearDemoData(); forgetFutureState(); "Demo data cleared" } }
        SpikeButton("+1 hour") { runAndRefresh { demo.moveClockBy(Duration.ofHours(1)); "Moved 1 hour" } }
        SpikeButton("+1 day") { runAndRefresh { demo.moveClockBy(Duration.ofDays(1)); "Moved 1 day" } }
        SpikeButton("Set clock to a day and time") {
            pickDateTime(context, start = now) { picked -> runAndRefresh { demo.setClockTo(picked); "Clock set to $picked" } }
        }
        SpikeButton("10 min before the next risky window") {
            runAndRefresh { if (demo.jumpBeforeNextRiskyWindow()) "Jumped" else "No risky window" }
        }
        SpikeButton("Into the next risky window") {
            runAndRefresh { if (demo.jumpIntoNextRiskyWindow()) "Jumped" else "No risky window" }
        }
        SpikeButton("Back to real time") {
            runAndRefresh { demo.backToRealTime(); forgetFutureState(); "Real time, recording resumed" }
        }
        Text("Triggers: heads-up now, and the pause screen for the app in front 10 s later (uses the last app the monitor saw).")
        SpikeButton("Heads-up now") {
            runAndRefresh {
                val shown = container.headsUp.showNowForDebug()
                if (shown) "Heads-up sent" else "No risky window in the last 28 days"
            }
        }
        SpikeButton("Pause screen in 10 s") {
            fireTestNudgeSoon(context)
            lastResult = "Pause screen scheduled"
        }
        PinHackathonButton(onResult = { lastResult = it })
        if (lastResult.isNotEmpty()) Text(lastResult)
    }
}

@Composable
private fun WindDownCard(refreshCount: Int, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val windDown = context.appContainer.windDown
    val scope = rememberCoroutineScope()
    val state by windDown.state.collectAsState()
    val status = remember(refreshCount, state) {
        "State: $state\n" +
            "Do Not Disturb access: ${hasPolicyAccess(context)}\n" +
            "WRITE_SECURE_SETTINGS: ${hasWriteSecureSettings(context)}, color correction on: ${daltonizerEnabled(context)}"
    }
    fun runAndRefresh(action: suspend () -> Unit) {
        scope.launch {
            action()
            onRefresh()
        }
    }
    SpikeCard("7. Wind-down (#10)", status) {
        Text("Reads the demo clock. Without a permission that part is skipped.")
        if (state == DisplayState.NONE) {
            SpikeButton("Start wind-down now") { runAndRefresh { windDown.startNow() } }
        } else {
            SpikeButton("Stop") { runAndRefresh { windDown.endNow() } }
        }
        SpikeButton("Check now (after time travel)") { runAndRefresh { windDown.checkNow() } }
    }
}

@Composable
private fun SpikeCard(title: String, status: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(status, style = MaterialTheme.typography.bodyMedium)
            content()
        }
    }
}

@Composable
private fun SpikeButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(label) }
}

private fun packageUri(context: Context): Uri = Uri.parse("package:${context.packageName}")

private fun openSettings(context: Context, action: String, data: Uri? = null) {
    val intent = Intent(action).setData(data)
    context.startActivity(intent)
}

// The monitor stops recording only while time travel is on; the pause screen works either way.
fun timeTravelStatus(travelling: Boolean): String =
    if (travelling) "Time travel: on (recording paused, pause screen still on)" else "Time travel: off (recording usage)"
