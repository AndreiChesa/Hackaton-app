package com.example.wellness_phone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.util.DEFAULT_QUEST_RADIUS_METERS
import com.example.wellness_phone.util.formatDistance
import com.example.wellness_phone.viewmodel.DwellProgress

private val StatusShape = RoundedCornerShape(14.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestBottomSheet(
    quest: Quest,
    isUserTask: Boolean,
    distanceMeters: Double?,
    isUserAtQuest: Boolean,
    isCheckingLocation: Boolean,
    dwell: DwellProgress?,
    onAddAsTask: () -> Unit,
    onImHere: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (isUserTask) YourTaskBadge()
            PlaceTitle(quest)
            if (quest.address.isNotBlank()) {
                Text(quest.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            DistanceInfo(distanceMeters, isUserAtQuest)
            QuestVerificationStatus(
                isCompleted = quest.isCompleted,
                isUserTask = isUserTask,
                isCheckingLocation = isCheckingLocation,
                dwell = dwell,
                onAddAsTask = onAddAsTask,
                onImHere = onImHere,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

// The same pictogram as the pin; decorative, so TalkBack reads only the title.
@Composable
private fun PlaceTitle(quest: Quest) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(quest.category.pictogram()), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(quest.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    }
}

@Composable
private fun YourTaskBadge() {
    Text(
        text = stringResource(R.string.quest_badge_my_task),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

// Each distance state has its own icon and words, not only its own colour.
@Composable
private fun DistanceInfo(distanceMeters: Double?, isUserAtQuest: Boolean) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    when {
        distanceMeters == null -> StatusRow(
            icon = rememberVectorPainter(Icons.Outlined.Info),
            text = stringResource(R.string.quest_distance_unavailable),
            tint = muted,
        )
        isUserAtQuest -> StatusRow(
            icon = rememberVectorPainter(Icons.Filled.LocationOn),
            text = stringResource(R.string.quest_distance_in_range, formatDistance(distanceMeters)),
            tint = MaterialTheme.colorScheme.primary,
        )
        else -> StatusRow(
            icon = rememberVectorPainter(Icons.Outlined.Place),
            text = stringResource(R.string.quest_distance_away, formatDistance(distanceMeters)),
            tint = muted,
        )
    }
}

@Composable
private fun QuestVerificationStatus(
    isCompleted: Boolean,
    isUserTask: Boolean,
    isCheckingLocation: Boolean,
    dwell: DwellProgress?,
    onAddAsTask: () -> Unit,
    onImHere: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, StatusShape)
            .padding(16.dp),
    ) {
        if (isCompleted) {
            StatusRow(
                icon = painterResource(R.drawable.ic_check_circle),
                text = stringResource(R.string.quest_completed_label),
                tint = ExtendedTheme.colors.success,
                style = MaterialTheme.typography.titleMedium,
            )
            return@Column
        }
        if (dwell != null) DwellStatus(dwell) else ImHereHint()
        if (!isUserTask) {
            OutlinedButton(onClick = onAddAsTask, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.quest_add_as_task_button))
            }
        }
        ImHereButton(isCheckingLocation, onImHere)
    }
}

@Composable
private fun DwellStatus(dwell: DwellProgress) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.dwell_in_progress_sheet),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Text(
            "${dwell.elapsedLabel} / ${dwell.requiredLabel}",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
    }
    DwellProgressBar(dwell.fraction)
}

@Composable
private fun ImHereHint() {
    Text(
        text = stringResource(R.string.quest_im_here_hint, DEFAULT_QUEST_RADIUS_METERS.toInt()),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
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
        if (isCheckingLocation) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.quest_checking_location))
        } else {
            Text(stringResource(R.string.quest_im_here_button))
        }
    }
}
