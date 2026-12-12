package com.example.wellness_phone.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.ui.theme.Spacing
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

private val MIN_TOUCH_HEIGHT = 48.dp
private val ICON_SIZE = 16.dp

// The learned pattern in one quiet line at the top of the home tab; a tap opens Profile, where the grid is.
@Composable
fun UsualHoursLine(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalContext.current.appContainer
    val windows by produceState<List<RiskyWindow>?>(null, rememberRiskGridInputs()) {
        value = container.learnedRiskyWindows.current()
    }
    val loaded = windows ?: return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH_HEIGHT)
            .clickable(role = Role.Button, onClick = onOpen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_schedule),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(ICON_SIZE),
        )
        Text(
            usualHoursText(usualHours(loaded)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun usualHoursText(hours: UsualHours?): String {
    if (hours == null) return stringResource(R.string.usual_hours_none)
    val time = LocalTime.of(hours.startHour, 0).format(CLOCK_TIME_FORMAT)
    return when (hours.days) {
        UsualDays.WEEKDAYS -> stringResource(R.string.usual_hours_weekdays, time)
        UsualDays.WEEKENDS -> stringResource(R.string.usual_hours_weekends, time)
        UsualDays.MOST_DAYS -> stringResource(R.string.usual_hours_most_days, time)
        UsualDays.ONE_DAY -> stringResource(R.string.usual_hours_one_day, time, dayName(hours))
        UsualDays.SOME_DAYS -> stringResource(R.string.usual_hours_some_days, time)
    }
}

private fun dayName(hours: UsualHours): String =
    hours.singleDay?.getDisplayName(TextStyle.FULL, Locale.ENGLISH).orEmpty()
