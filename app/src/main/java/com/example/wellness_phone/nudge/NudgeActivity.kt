package com.example.wellness_phone.nudge

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.MainActivity
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.NudgeChoice
import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.ui.theme.DuskHeader
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val EXTRA_NUDGE_ID = "nudge_id"
private const val EXTRA_PACKAGE = "package_name"
private const val EXTRA_REASON = "reason"
private const val EXTRA_REASON_TEXT = "reason_text"
private const val SECOND_MS = 1_000L
private val SCREEN_PADDING = 24.dp
private val ITEM_SPACING = 16.dp
private val TAG_SPACING = 8.dp
private val TAG_ICON_SIZE = 18.dp
private val OUTLINE_WIDTH = 1.dp

private data class ReasonTagText(@param:StringRes val label: Int, @param:DrawableRes val icon: Int)

private val REASON_TAGS = mapOf(
    FlagReason.RISKY_HOUR to ReasonTagText(R.string.nudge_reason_risky_hour, R.drawable.ic_schedule),
    FlagReason.OVER_BUDGET to ReasonTagText(R.string.nudge_reason_over_budget, R.drawable.ic_data_usage),
    FlagReason.AFTER_WIND_DOWN to ReasonTagText(R.string.nudge_reason_wind_down, R.drawable.ic_dark_mode),
    FlagReason.LONG_SESSION to ReasonTagText(R.string.nudge_reason_long_session, R.drawable.ic_hourglass),
)

/**
 * Full-screen pause (issue #1, "Notifications vs friction"): closing the app is one tap, and "Open anyway"
 * becomes active after a short countdown. A delay is friction, not a block.
 */
class NudgeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is dark-only, so the system bars always use light icons, as in MainActivity.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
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
                    reason = reason,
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
    reason: FlagReason,
    reasonText: String,
    plan: String?,
    task: NudgeTask?,
    countdownSeconds: Int,
    onChoice: (NudgeChoice) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(SCREEN_PADDING),
            verticalArrangement = Arrangement.spacedBy(ITEM_SPACING, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ReasonTag(reason)
            Text(headline, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(reasonText, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            if (plan != null) PlanCard(plan)
            Button(onClick = { onChoice(NudgeChoice.CLOSED_APP) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nudge_close_app))
            }
            if (task != null) {
                FilledTonalButton(onClick = { onChoice(NudgeChoice.TASK) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.nudge_task, task.title, task.minutes))
                }
            }
            FilledTonalButton(onClick = { onChoice(NudgeChoice.BREAK) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nudge_break))
            }
            OpenAnywayButton(countdownSeconds) { onChoice(NudgeChoice.OPEN_ANYWAY) }
        }
    }
}

// Each reason has an icon and a label, so it still reads when wind-down turns the screen gray.
@Composable
private fun ReasonTag(reason: FlagReason) {
    val tag = REASON_TAGS[reason] ?: return
    if (reason == FlagReason.RISKY_HOUR) {
        DuskHeader(stringResource(tag.label), icon = tag.icon)
        return
    }
    val tone = if (reason == FlagReason.OVER_BUDGET) ExtendedTheme.colors.overPlan else MaterialTheme.colorScheme.onSurfaceVariant
    Row(horizontalArrangement = Arrangement.spacedBy(TAG_SPACING), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(tag.icon), contentDescription = null, tint = tone, modifier = Modifier.size(TAG_ICON_SIZE))
        Text(stringResource(tag.label), style = MaterialTheme.typography.labelLarge, color = tone)
    }
}

@Composable
private fun PlanCard(plan: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Text(
            stringResource(R.string.nudge_plan, plan),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(ITEM_SPACING),
        )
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
    // The countdown is the one number on the screen, so it stays readable while the button waits.
    val waiting = secondsLeft > 0
    val borderColor = if (waiting) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outline
    OutlinedButton(
        onClick = onClick,
        enabled = !waiting,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant),
        border = BorderStroke(OUTLINE_WIDTH, borderColor),
    ) {
        val label = if (waiting) {
            stringResource(R.string.nudge_open_anyway_countdown, secondsLeft)
        } else {
            stringResource(R.string.nudge_open_anyway)
        }
        Text(label)
    }
}
