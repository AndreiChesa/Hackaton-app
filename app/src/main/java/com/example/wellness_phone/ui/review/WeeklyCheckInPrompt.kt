package com.example.wellness_phone.ui.review

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.WeeklyCheckInEntity
import com.example.wellness_phone.viewmodel.usageDayStarts
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** The check-in is offered from Sunday, the last day of its week, until this week's one is saved. */
fun isWeeklyCheckInDue(today: LocalDate, checkIns: List<WeeklyCheckInEntity>): Boolean {
    if (today.dayOfWeek != DayOfWeek.SUNDAY) return false
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
    return checkIns.none { it.weekStart == weekStart }
}

/** Shows the weekly review in place of [content] while it is open, so the Tasks tab can open it too. */
@Composable
fun WithWeeklyReview(isActive: Boolean, content: @Composable (openReview: () -> Unit) -> Unit) {
    var showReview by rememberSaveable { mutableStateOf(false) }
    if (showReview) {
        WeeklyReviewScreen(onDone = { showReview = false }, isActive = isActive)
        return
    }
    content { showReview = true }
}

@Composable
fun WeeklyCheckInPrompt(onOpen: () -> Unit) {
    val container = LocalContext.current.appContainer
    val dueFlow = remember {
        combine(container.streakRepository.observeCheckIns(), usageDayStarts(container.clock)) { checkIns, dayStart ->
            isWeeklyCheckInDue(dayStart.atZone(container.clock.zone).toLocalDate(), checkIns)
        }
    }
    val due by dueFlow.collectAsState(initial = false)
    if (!due) return
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(
            text = stringResource(R.string.tasks_check_in_ready),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}
