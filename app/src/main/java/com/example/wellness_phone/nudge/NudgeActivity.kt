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
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.NudgeChoice
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import kotlinx.coroutines.launch

private const val EXTRA_NUDGE_ID = "nudge_id"
private const val EXTRA_REASON = "reason"

/** Full-screen pause; issue #1: one tap on any option closes it and nothing blocks the app. */
class NudgeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val nudgeId = intent.getLongExtra(EXTRA_NUDGE_ID, 0)
        val reason = intent.getStringExtra(EXTRA_REASON).orEmpty()
        setContent {
            WellnessphoneTheme {
                BackHandler { choose(nudgeId, NudgeChoice.DISMISSED) }
                val task by produceState<NudgeTask?>(null) {
                    value = pickTask(appContainer.nudgeTaskSource.tasks(), nudgeId)
                }
                NudgeScreen(
                    reason = reason,
                    task = task,
                    onTask = { choose(nudgeId, NudgeChoice.TASK) },
                    onBreak = { choose(nudgeId, NudgeChoice.BREAK) },
                    onOpenAnyway = { choose(nudgeId, NudgeChoice.OPEN_ANYWAY) },
                )
            }
        }
    }

    private fun choose(nudgeId: Long, choice: NudgeChoice) {
        val container = appContainer
        // The app scope outlives this activity, so the write finishes after finish().
        container.appScope.launch { container.nudgeRepository.setChoice(nudgeId, choice) }
        getSystemService(NotificationManager::class.java).cancel(NUDGE_NOTIFICATION_ID)
        when (choice) {
            NudgeChoice.TASK -> startActivity(Intent(this, MainActivity::class.java))
            NudgeChoice.BREAK -> startBreak()
            NudgeChoice.OPEN_ANYWAY, NudgeChoice.DISMISSED -> Unit
        }
        finish()
    }

    private fun startBreak() {
        appContainer.nudgeSnooze.startBreak(appContainer.clock.instant())
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
    }

    companion object {
        fun intent(context: Context, nudge: Nudge): Intent =
            Intent(context, NudgeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_NUDGE_ID, nudge.id)
                .putExtra(EXTRA_REASON, nudge.reasonText)
    }
}

@Composable
private fun NudgeScreen(
    reason: String,
    task: NudgeTask?,
    onTask: () -> Unit,
    onBreak: () -> Unit,
    onOpenAnyway: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.nudge_title), style = MaterialTheme.typography.headlineMedium)
            Text(reason, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            if (task != null) {
                Button(onClick = onTask, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.nudge_task, task.title, task.minutes))
                }
            }
            OutlinedButton(onClick = onBreak, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nudge_break))
            }
            TextButton(onClick = onOpenAnyway, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nudge_open_anyway))
            }
        }
    }
}
