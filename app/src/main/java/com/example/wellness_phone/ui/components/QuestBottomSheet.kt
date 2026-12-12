package com.example.wellness_phone.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonGreen
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary
import com.example.wellness_phone.util.DEFAULT_QUEST_RADIUS_METERS
import com.example.wellness_phone.util.formatDistance
import com.example.wellness_phone.viewmodel.DwellProgress

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val NeonBorder = Brush.horizontalGradient(listOf(NeonCyan, NeonMagenta))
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
        shape = SheetShape,
        containerColor = SheetBackground,
        contentColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(BorderStroke(1.5.dp, NeonBorder), SheetShape)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .background(NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
            )

            Text(
                text = stringResource(if (isUserTask) R.string.quest_badge_my_task else R.string.quest_badge_18gym),
                color = if (isUserTask) NeonCyan else NeonMagenta,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .border(1.dp, if (isUserTask) NeonCyan else NeonMagenta, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )

            Text(quest.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            if (quest.address.isNotBlank()) {
                Text(quest.address, fontSize = 15.sp, lineHeight = 22.sp, color = TextSecondary)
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

@Composable
private fun DistanceInfo(distanceMeters: Double?, isUserAtQuest: Boolean) {
    val (text, color) = when {
        distanceMeters == null -> stringResource(R.string.quest_distance_unavailable) to TextSecondary
        isUserAtQuest -> stringResource(R.string.quest_distance_in_range, formatDistance(distanceMeters)) to NeonGreen
        else -> stringResource(R.string.quest_distance_away, formatDistance(distanceMeters)) to NeonCyan
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(50)))
        Spacer(Modifier.width(10.dp))
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium)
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
    val borderColor = when {
        isCompleted -> NeonGreen
        dwell != null -> NeonMagenta
        else -> NeonCyan.copy(alpha = 0.4f)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(borderColor.copy(alpha = 0.08f), StatusShape)
            .border(1.dp, borderColor, StatusShape)
            .padding(16.dp),
    ) {
        when {
            isCompleted -> Text(
                text = stringResource(R.string.quest_completed_label),
                color = NeonGreen,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            else -> {
                if (dwell != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.dwell_in_progress_sheet),
                            color = NeonMagenta,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${dwell.elapsedLabel} / ${dwell.requiredLabel}",
                            color = NeonCyan,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    DwellProgressBar(dwell.fraction)
                } else {
                    Text(
                        text = stringResource(R.string.quest_im_here_hint, DEFAULT_QUEST_RADIUS_METERS.toInt()),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }

                if (!isUserTask) {
                    OutlinedButton(
                        onClick = onAddAsTask,
                        border = BorderStroke(1.dp, NeonMagenta),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.quest_add_as_task_button),
                            color = NeonMagenta,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Button(
                    onClick = onImHere,
                    enabled = !isCheckingLocation,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = SheetBackground,
                        disabledContainerColor = SheetBackground,
                        disabledContentColor = TextSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    if (isCheckingLocation) {
                        CircularProgressIndicator(
                            color = NeonCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.quest_checking_location), fontWeight = FontWeight.SemiBold)
                    } else {
                        Text(stringResource(R.string.quest_im_here_button), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
