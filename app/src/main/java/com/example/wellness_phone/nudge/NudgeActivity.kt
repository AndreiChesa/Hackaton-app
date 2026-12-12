package com.example.wellness_phone.nudge

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.AppContainer
import com.example.wellness_phone.AppLaunch
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.NudgeChoice
import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.ui.theme.DuskHeader
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import com.example.wellness_phone.viewmodel.MainTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration

private const val EXTRA_NUDGE_ID = "nudge_id"
private const val EXTRA_PACKAGE = "package_name"
private const val EXTRA_REASON = "reason"
private const val EXTRA_REASON_TEXT = "reason_text"
// The label changes once a second; checking more often keeps it from lagging behind the saved end time.
private const val COUNTDOWN_TICK_MS = 200L
private val SCREEN_PADDING = 24.dp
// Keeps the buttons a comfortable width in landscape and on tablets.
private val MAX_CONTENT_WIDTH = 560.dp
private val ITEM_SPACING = 16.dp
private val TAG_SPACING = 8.dp
private val TAG_ICON_SIZE = 18.dp
private val OUTLINE_WIDTH = 1.dp

private data class ReasonTagText(@param:StringRes val label: Int, @param:DrawableRes val icon: Int)

private val REASON_TAGS = mapOf(
    FlagReason.RISKY_HOUR to ReasonTagText(R.string.nudge_reason_risky_hour, R.drawable.ic_schedule),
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
        // Bar icons follow the system light or dark setting, like the app's theme.
        enableEdgeToEdge()
        val nudgeId = intent.getLongExtra(EXTRA_NUDGE_ID, 0)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val reason = intent.getStringExtra(EXTRA_REASON)?.let(FlagReason::valueOf) ?: FlagReason.OPENED
        val reasonText = intent.getStringExtra(EXTRA_REASON_TEXT).orEmpty()
        val container = appContainer
        setContent {
            WellnessphoneTheme {
                // Back leaves the app like "Close app", so it is not a way around the countdown.
                BackHandler { closeApp(nudgeId, packageName) }
                val task by produceState<NudgeTask?>(null) { value = pickTask(tasksNotDoneToday(container), nudgeId) }
                val plan by produceState<String?>(null) { value = container.nudgeSettings.current().ifThenPlan }
                NudgeScreen(
                    headline = nudgeHeadline(resources, nudgeId),
                    reason = reason,
                    reasonText = reasonText,
                    plan = plan,
                    task = task,
                    countdown = openAnywayCountdown(reason),
                    actions = PauseActions(
                        onClose = { closeApp(nudgeId, packageName) },
                        onTask = { doTask(nudgeId, packageName, it) },
                        onOpenAnyway = { openAnyway(nudgeId, packageName) },
                    ),
                )
            }
        }
    }

    private fun closeApp(nudgeId: Long, packageName: String) {
        markLeft(packageName)
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
        finishWith(nudgeId, NudgeChoice.CLOSED_APP)
    }

    // A placeholder is added first, so the task the user chose is waiting in their list.
    private fun doTask(nudgeId: Long, packageName: String, task: NudgeTask) {
        val container = appContainer
        markLeft(packageName)
        if (task.taskId == null) {
            container.appScope.launch { container.tasksRepository.addTask(task.title, task.minutes) }
        }
        startActivity(AppLaunch.intent(this, MainTab.TASKS))
        finishWith(nudgeId, NudgeChoice.TASK)
    }

    private fun openAnyway(nudgeId: Long, packageName: String) {
        appContainer.appOpens.markSeen(packageName, appContainer.clock.instant())
        finishWith(nudgeId, NudgeChoice.OPEN_ANYWAY)
    }

    // Without "Open anyway" the app was not really opened, so opening it again shows the pause screen again.
    private fun markLeft(packageName: String) {
        appContainer.appOpens.markLeft(packageName, appContainer.clock.instant())
    }

    private fun finishWith(nudgeId: Long, choice: NudgeChoice) {
        val container = appContainer
        // The app scope outlives this activity, so the write finishes after finish().
        container.appScope.launch { container.nudgeRepository.setChoice(nudgeId, choice) }
        getSystemService(NotificationManager::class.java).cancel(NotificationIds.PAUSE_SCREEN_FALLBACK)
        finish()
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

private suspend fun tasksNotDoneToday(container: AppContainer): List<NudgeTask> {
    val clock = container.clock
    return activeTasksOrPlaceholders(container.tasksRepository, usageDayStart(clock.instant(), clock.zone))
}

private class PauseActions(
    val onClose: () -> Unit,
    val onTask: (NudgeTask) -> Unit,
    val onOpenAnyway: () -> Unit,
)

@Composable
private fun NudgeScreen(
    headline: String,
    reason: FlagReason,
    reasonText: String,
    plan: String?,
    task: NudgeTask?,
    countdown: Duration,
    actions: PauseActions,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
        CenteredScrollColumn {
            ReasonTag(reason)
            Text(
                headline,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(reasonText, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            if (plan != null) PlanCard(plan)
            Button(onClick = actions.onClose, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nudge_close_app))
            }
            if (task != null) {
                FilledTonalButton(onClick = { actions.onTask(task) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.nudge_task, task.title, task.minutes))
                }
            }
            OpenAnywayButton(countdown, actions.onOpenAnyway)
        }
    }
}

// Centred while the content fits; scrolls in landscape or at a large font size.
@Composable
private fun CenteredScrollColumn(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val screenHeight = maxHeight
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = MAX_CONTENT_WIDTH)
                    .fillMaxWidth()
                    .heightIn(min = screenHeight)
                    .padding(SCREEN_PADDING),
                verticalArrangement = Arrangement.spacedBy(ITEM_SPACING, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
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
    val tone = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun OpenAnywayButton(countdown: Duration, onClick: () -> Unit) {
    // Saved so the countdown goes on across a rotation instead of starting again. Elapsed real time, not the
    // app clock: this is a UI timer, and a demo clock moved meanwhile must not stretch or skip it.
    val endMillis = rememberSaveable { SystemClock.elapsedRealtime() + countdown.toMillis() }
    val secondsLeft by produceState(secondsUntil(endMillis, SystemClock.elapsedRealtime())) {
        while (value > 0) {
            delay(COUNTDOWN_TICK_MS)
            value = secondsUntil(endMillis, SystemClock.elapsedRealtime())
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
        if (waiting) {
            val spoken = pluralStringResource(R.plurals.pause_open_anyway_countdown_spoken, secondsLeft, secondsLeft)
            Text(
                stringResource(R.string.nudge_open_anyway_countdown, secondsLeft),
                modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
            )
        } else {
            Text(stringResource(R.string.nudge_open_anyway))
        }
    }
}
