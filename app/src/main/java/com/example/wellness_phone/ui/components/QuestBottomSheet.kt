package com.example.wellness_phone.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.ui.screens.text
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.ui.theme.Spacing
import com.example.wellness_phone.util.DEFAULT_QUEST_RADIUS_METERS
import com.example.wellness_phone.viewmodel.DwellProgress
import com.example.wellness_phone.viewmodel.MapMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestBottomSheet(
    quest: Quest,
    isUserTask: Boolean,
    checkStatus: MapMessage?,
    isCheckingLocation: Boolean,
    dwell: DwellProgress?,
    onAddAsTask: () -> Unit,
    onImHere: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                PlaceTitle(quest)
                PlaceDetails(quest, isUserTask)
            }
            CheckStatusLine(
                status = checkStatus,
                isChecking = isCheckingLocation,
                isCompleted = quest.isCompleted,
                onOpenSettings = onOpenSettings,
            )
            if (!quest.isCompleted) {
                QuestVerificationStatus(
                    isUserTask = isUserTask,
                    isCheckingLocation = isCheckingLocation,
                    dwell = dwell,
                    onAddAsTask = onAddAsTask,
                    onImHere = onImHere,
                )
            }
            Spacer(Modifier.height(Spacing.s))
        }
    }
}

// The same pictogram as the pin; decorative, so TalkBack reads only the title.
@Composable
private fun PlaceTitle(quest: Quest) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Icon(painterResource(quest.category.pictogram()), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(quest.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    }
}

// "Your task" is a word in the quiet line under the title, not a tinted badge.
@Composable
// "Your task" for the user's own tasks, the kind of place (Café, Park, ...) for places from the map search.
private fun PlaceDetails(quest: Quest, isUserTask: Boolean) {
    val kindRes = if (isUserTask) R.string.quest_badge_my_task else quest.category.labelRes()
    val details = listOfNotNull(
        kindRes?.let { stringResource(it) },
        quest.address.takeIf { it.isNotBlank() },
    )
    if (details.isEmpty()) return
    Text(
        details.joinToString(separator = ", "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// One line says what "I'm here" is doing or found, so its outcome is never hidden under the sheet.
// Once the place is done, "Completed" is that outcome.
@Composable
private fun CheckStatusLine(
    status: MapMessage?,
    isChecking: Boolean,
    isCompleted: Boolean,
    onOpenSettings: () -> Unit,
) {
    Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        when {
            isChecking -> CheckingRow()
            isCompleted -> StatusRow(
                icon = painterResource(R.drawable.ic_check_circle),
                text = stringResource(R.string.quest_completed_label),
                tint = ExtendedTheme.colors.success,
                style = MaterialTheme.typography.bodyLarge,
            )
            status != null -> CheckOutcome(status, onOpenSettings)
            else -> StatusRow(
                icon = rememberVectorPainter(Icons.Outlined.Info),
                text = stringResource(R.string.quest_im_here_hint, DEFAULT_QUEST_RADIUS_METERS.toInt()),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun CheckingRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        Text(
            stringResource(R.string.quest_checking_location),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Each outcome has its own icon and words, not only its own colour.
@Composable
private fun CheckOutcome(status: MapMessage, onOpenSettings: () -> Unit) {
    val isDone = status is MapMessage.TaskCompleted || status is MapMessage.TaskCompletedAfterDwell
    StatusRow(
        icon = when {
            isDone -> painterResource(R.drawable.ic_check_circle)
            status is MapMessage.TooFar -> rememberVectorPainter(Icons.Outlined.Place)
            else -> rememberVectorPainter(Icons.Outlined.Info)
        },
        text = status.text(LocalResources.current),
        tint = if (isDone) ExtendedTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
    if (status.opensSettings) {
        TextButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.map_msg_location_settings))
        }
    }
}

@Composable
private fun QuestVerificationStatus(
    isUserTask: Boolean,
    isCheckingLocation: Boolean,
    dwell: DwellProgress?,
    onAddAsTask: () -> Unit,
    onImHere: () -> Unit,
) {
    // No box: "I'm here" as the one filled button and "Add as task" as text under it.
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
        if (dwell != null) DwellStatus(dwell)
        ImHereButton(isCheckingLocation, onImHere)
        if (!isUserTask) {
            TextButton(onClick = onAddAsTask, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.quest_add_as_task_button))
            }
        }
    }
}

@Composable
private fun DwellStatus(dwell: DwellProgress) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.dwell_in_progress_sheet),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            "${dwell.elapsedLabel} / ${dwell.requiredLabel}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    DwellProgressBar(dwell.fraction)
}

@Composable
private fun ImHereButton(isCheckingLocation: Boolean, onImHere: () -> Unit) {
    Button(
        onClick = onImHere,
        enabled = !isCheckingLocation,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Text(stringResource(R.string.quest_im_here_button))
    }
}
