package com.example.wellness_phone.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.data.CHECK_IN_SCALE
import com.example.wellness_phone.data.NIGHTS_SLEEP_DELAYED_RANGE

// Keys and scales are fixed by the backend contract (comment on #18); only the wording is ours.
enum class CheckInQuestion(
    val scale: IntRange,
    @get:StringRes val text: Int,
    @get:StringRes val lowLabel: Int,
    @get:StringRes val highLabel: Int,
) {
    FELT_CONTROL(CHECK_IN_SCALE, R.string.checkin_felt_control, R.string.checkin_not_at_all, R.string.checkin_completely),
    FOCUS(CHECK_IN_SCALE, R.string.checkin_focus, R.string.checkin_very_hard, R.string.checkin_very_easy),
    NIGHTS_SLEEP_DELAYED(NIGHTS_SLEEP_DELAYED_RANGE, R.string.checkin_nights_sleep_delayed, R.string.checkin_none, R.string.checkin_every_evening),
    WEEK_MOOD(CHECK_IN_SCALE, R.string.checkin_week_mood, R.string.checkin_very_hard, R.string.checkin_very_good),
    OFFLINE_SATISFACTION(CHECK_IN_SCALE, R.string.checkin_offline_satisfaction, R.string.checkin_not_at_all, R.string.checkin_very_satisfied),
}

fun isComplete(answers: Map<CheckInQuestion, Int>): Boolean =
    CheckInQuestion.entries.all { answers[it] in it.scale }

// savedAnswers holds this week's stored check-in, or is empty if it has not been answered yet.
@Composable
fun WeeklyCheckIn(
    savedAnswers: Map<CheckInQuestion, Int>,
    onSave: (Map<CheckInQuestion, Int>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var answers by remember(savedAnswers) { mutableStateOf(savedAnswers) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.checkin_text), style = MaterialTheme.typography.bodyMedium)
        CheckInQuestion.entries.forEach { question ->
            QuestionScale(question, answers[question]) { answers = answers + (question to it) }
        }
        Button(onClick = { onSave(answers) }, enabled = isComplete(answers), modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.checkin_save))
        }
        if (isComplete(savedAnswers)) {
            Text(stringResource(R.string.checkin_saved), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun QuestionScale(question: CheckInQuestion, selected: Int?, onSelect: (Int) -> Unit) {
    val values = question.scale.toList()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(question.text), style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            values.forEachIndexed { index, value ->
                SegmentedButton(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    shape = SegmentedButtonDefaults.itemShape(index, values.size),
                    icon = {},
                ) { Text(value.toString()) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(question.lowLabel), style = MaterialTheme.typography.labelSmall)
            Text(stringResource(question.highLabel), style = MaterialTheme.typography.labelSmall)
        }
    }
}
