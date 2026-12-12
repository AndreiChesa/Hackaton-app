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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonGreen
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary
import com.example.wellness_phone.util.DEFAULT_QUEST_RADIUS_METERS
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.formatDistance
import com.example.wellness_phone.util.formatDurationWords
import com.example.wellness_phone.viewmodel.DwellProgress

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val NeonBorder = Brush.horizontalGradient(listOf(NeonCyan, NeonMagenta))
private val StatusShape = RoundedCornerShape(14.dp)

/** Detaliile unei săli 18 GYM. Nu există buton de completare: sala se completează singură după timpul petrecut în ea. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestBottomSheet(
    quest: Quest,
    distanceMeters: Double?,
    isUserAtQuest: Boolean,
    dwell: DwellProgress?,
    dwellMode: DwellMode,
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
                text = "18 GYM",
                color = NeonMagenta,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .border(1.dp, NeonMagenta, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )

            Text(quest.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            if (quest.address.isNotBlank()) {
                Text(quest.address, fontSize = 15.sp, lineHeight = 22.sp, color = TextSecondary)
            }

            DistanceInfo(distanceMeters, isUserAtQuest)
            DwellStatus(isCompleted = quest.isCompleted, dwell = dwell, dwellMode = dwellMode)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DistanceInfo(distanceMeters: Double?, isUserAtQuest: Boolean) {
    val (text, color) = when {
        distanceMeters == null -> "Distanța e indisponibilă: activează locația" to TextSecondary
        isUserAtQuest -> "Ești în sală (${formatDistance(distanceMeters)})" to NeonGreen
        else -> "La ${formatDistance(distanceMeters)} de tine" to NeonCyan
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(50)))
        Spacer(Modifier.width(10.dp))
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

/** Starea task-ului: completat, cronometru în curs sau instrucțiunea de pornire. */
@Composable
private fun DwellStatus(isCompleted: Boolean, dwell: DwellProgress?, dwellMode: DwellMode) {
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
            isCompleted -> Text("Sală completată ✓", color = NeonGreen, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            dwell != null -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("În curs · rămâi în sală", color = NeonMagenta, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(
                        "${dwell.elapsedLabel} / ${dwell.requiredLabel}",
                        color = NeonCyan,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                DwellProgressBar(dwell.fraction)
            }
            else -> Text(
                text = "Intră în sală (rază ${DEFAULT_QUEST_RADIUS_METERS.toInt()} m) și rămâi " +
                    "${formatDurationWords(dwellMode.requiredMillis)}: task-ul se completează automat.",
                color = TextSecondary,
                fontSize = 15.sp,
                lineHeight = 21.sp,
            )
        }
    }
}
