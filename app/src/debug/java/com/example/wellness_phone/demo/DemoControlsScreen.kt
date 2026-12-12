package com.example.wellness_phone.demo

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.monitor.MonitorStarter
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

// Debug builds only: the controls the stage demo needs, in the order it uses them.
@Composable
fun DemoControlsScreen(refreshCount: Int, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val demo = container.demoMode
    val scope = rememberCoroutineScope()
    var lastResult by remember { mutableStateOf("") }
    val dataLoaded by demo.isDemoDataLoaded.collectAsState()
    val travelling by demo.isTimeTravelling.collectAsState()
    val quickDwell by demo.isQuickMapDwellOn.collectAsState()
    val now = remember(refreshCount, travelling) { LocalDateTime.now(container.clock).truncatedTo(ChronoUnit.MINUTES) }
    fun runAndRefresh(action: suspend () -> String) {
        scope.launch {
            lastResult = action()
            onRefresh()
        }
    }
    // The screen and Do Not Disturb follow the new time at once, as "Check now" does, not at the next pass.
    fun runAndRefreshAfterClockMove(action: suspend () -> String) = runAndRefresh {
        action().also { container.windDown.checkNow() }
    }
    // Both also drop what was written at a moved-ahead clock, so the phone is as it was before demo mode.
    val forgetFutureState: suspend () -> Unit = {
        val realNow = container.movableClock.realInstant()
        removeRowsDatedAfter(container.database, realNow)
        container.windDown.forgetEndsAfter(realNow)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Demo controls", style = MaterialTheme.typography.headlineSmall)
        Text(demoDataStatus(dataLoaded))
        Text(timeTravelStatus(travelling))
        Text("App clock: $now")
        DemoButton("Load demo data (usage, tasks, streak)") { runAndRefresh { demo.loadDemoData(); "Demo data loaded" } }
        DemoButton("Clear demo data") { runAndRefresh { demo.clearDemoData(); forgetFutureState(); "Demo data cleared" } }
        DemoButton("Into the next usual hour") {
            runAndRefreshAfterClockMove { if (demo.jumpIntoNextRiskyWindow()) "Jumped" else "No usual hour yet" }
        }
        DemoButton("10 min before the next usual hour") {
            runAndRefreshAfterClockMove { if (demo.jumpBeforeNextRiskyWindow()) "Jumped" else "No usual hour yet" }
        }
        DemoButton("+1 hour") { runAndRefreshAfterClockMove { demo.moveClockBy(Duration.ofHours(1)); "Moved 1 hour" } }
        DemoButton("Set clock…") {
            pickDateTime(context, start = now) { picked -> runAndRefreshAfterClockMove { demo.setClockTo(picked); "Clock set to $picked" } }
        }
        DemoButton("Back to real time") {
            runAndRefreshAfterClockMove { demo.backToRealTime(); forgetFutureState(); "Real time, recording resumed" }
        }
        DemoButton("Check now (after time travel)") { runAndRefresh { container.windDown.checkNow(); "Checked" } }
        DemoButton("Pause screen in 10 s") {
            fireTestNudgeSoon(context)
            lastResult = "Pause screen in 10 s: open the app now"
        }
        PinHackathonButton(onResult = { lastResult = it })
        DemoButton(if (quickDwell) "Map: 10 s visit timer is on (turn off)" else "Map: 10 s visit timer") {
            demo.setQuickMapDwell(!quickDwell)
        }
        DemoButton("Start monitor") {
            lastResult = if (MonitorStarter.startIfReady(context, onboardingDone = true)) "Monitor started" else "Usage access is off"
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
private fun DemoButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(label) }
}

fun demoDataStatus(loaded: Boolean): String = if (loaded) "Demo data: loaded" else "Demo data: not loaded"

// The monitor stops recording only while time travel is on; the pause screen works either way.
fun timeTravelStatus(travelling: Boolean): String =
    if (travelling) "Time travel: on (recording paused, pause screen still on)" else "Time travel: off (recording usage)"
