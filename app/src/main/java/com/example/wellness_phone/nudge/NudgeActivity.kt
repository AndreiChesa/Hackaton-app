package com.example.wellness_phone.nudge

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.MainActivity
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.NudgeChoice
import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val EXTRA_NUDGE_ID = "nudge_id"
private const val EXTRA_PACKAGE = "package_name"
private const val EXTRA_REASON = "reason"
private const val EXTRA_REASON_TEXT = "reason_text"
private const val SECOND_MS = 1_000L

/**
 * Full-screen pause (issue #1, "Notifications vs friction"): closing the app is one tap, and "Open anyway"
 * becomes active after a short countdown. A delay is friction, not a block.
 */
class NudgeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val nudgeId = intent.getLongExtra(EXTRA_NUDGE_ID, 0)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val reason = intent.getStringExtra(EXTRA_REASON)?.let(FlagReason::valueOf) ?: FlagReason.OPENED
        val reasonText = intent.getStringExtra(EXTRA_REASON_TEXT).orEmpty()
        setContent {
            WellnessphoneTheme {
                // Back leaves the app like "Close app", so it is not a way around the countdown.
                BackHandler { choose(nudgeId, packageName, NudgeChoice.CLOSED_APP) }
                val task by produceState<NudgeTask?>(null) {
                    value = pickTask(activeTasksOrPlaceholders(appContainer.tasksRepository), nudgeId)
                }
                val plan by produceState<String?>(null) {
                    value = appContainer.nudgeSettings.current().ifThenPlan
                }
                NudgeScreen(
                    headline = nudgeHeadline(nudgeId),
                    reasonText = reasonText,
                    plan = plan,
                    task = task,
                    countdownSeconds = openAnywayCountdown(reason).seconds.toInt(),
                    onChoice = { choose(nudgeId, packageName, it) },
                )
            }
        }
    }

    private fun choose(nudgeId: Long, packageName: String, choice: NudgeChoice) {
        val container = appContainer
        // The app scope outlives this activity, so the write finishes after finish().
        container.appScope.launch { container.nudgeRepository.setChoice(nudgeId, choice) }
        getSystemService(NotificationManager::class.java).cancel(NotificationIds.PAUSE_SCREEN_FALLBACK)
        when (choice) {
            NudgeChoice.CLOSED_APP -> goHome()
            NudgeChoice.TASK -> startActivity(Intent(this, MainActivity::class.java))
            NudgeChoice.BREAK -> startBreak()
            NudgeChoice.OPEN_ANYWAY -> container.appOpens.markSeen(packageName, container.clock.instant())
        }
        finish()
    }

    private fun startBreak() {
        appContainer.nudgeSnooze.startBreak(appContainer.clock.instant())
        goHome()
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
    }

    companion object {
        fun intent(context: Context, nudge: Nudge): Intent =
            Intent(context, NudgeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_NUDGE_ID, nudge.id)
                .putExtra(EXTRA_PACKAGE, nudge.packageName)
                .putExtra(EXTRA_REASON, nudge.reason.name)
                .putExtra(EXTRA_REASON_TEXT, nudge.reasonText)
    }
}

@Composable
private fun NudgeScreen(
    headline: String,
    reasonText: String,
    plan: String?,
    task: NudgeTask?,
    countdownSeconds: Int,
    onChoice: (NudgeChoice) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(headline, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(reasonText, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            if (plan != null) {
                Text(stringResource(R.string.nudge_plan, plan), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
            Button(onClick = { onChoice(NudgeChoice.CLOSED_APP) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nudge_close_app))
            }
            if (task != null) {
                OutlinedButton(onClick = { onChoice(NudgeChoice.TASK) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.nudge_task, task.title, task.minutes))
                }
            }
            OutlinedButton(onClick = { onChoice(NudgeChoice.BREAK) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nudge_break))
            }
            OpenAnywayButton(countdownSeconds) { onChoice(NudgeChoice.OPEN_ANYWAY) }
        }
    }
}

@Composable
private fun OpenAnywayButton(countdownSeconds: Int, onClick: () -> Unit) {
    // A UI delay, not a time read, so it stays outside the injected Clock rule.
    val secondsLeft by produceState(countdownSeconds) {
        while (value > 0) {
            delay(SECOND_MS)
            value -= 1
        }
    }
    TextButton(onClick = onClick, enabled = secondsLeft == 0, modifier = Modifier.fillMaxWidth()) {
        val label = if (secondsLeft > 0) {
            stringResource(R.string.nudge_open_anyway_countdown, secondsLeft)
        } else {
            stringResource(R.string.nudge_open_anyway)
        }
        Text(label)
    }
}
