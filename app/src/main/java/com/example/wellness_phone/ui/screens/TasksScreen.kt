package com.example.wellness_phone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.data.repository.ClujGymsFallback
import com.example.wellness_phone.ui.components.RetryCard
import com.example.wellness_phone.ui.theme.MapBackground
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonGreen
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.ui.theme.TextSecondary
import com.example.wellness_phone.util.DEFAULT_QUEST_RADIUS_METERS
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.formatDistance
import com.example.wellness_phone.util.formatDurationWords
import com.example.wellness_phone.util.formatElapsed
import com.example.wellness_phone.viewmodel.DwellProgress
import com.example.wellness_phone.viewmodel.MapUiState
import com.example.wellness_phone.viewmodel.QuestStatus
import com.example.wellness_phone.viewmodel.TaskItem

private val CardShape = RoundedCornerShape(18.dp)

/** Tab-ul Task-uri: lista quest-urilor cu statusul lor. Apăsarea pe un task îl arată pe hartă. */
@Composable
fun TasksScreen(
    state: MapUiState,
    onTaskClick: (questId: String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MapBackground)
            .safeDrawingPadding(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item { TasksHeader(state) }

            when {
                state.isLoading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
                state.loadFailed -> item {
                    RetryCard(onRetry = onRetry, modifier = Modifier.fillMaxWidth())
                }
                else -> items(state.tasks, key = { it.quest.id }) { task ->
                    TaskCard(task = task, onClick = { onTaskClick(task.quest.id) })
                }
            }

            item { UpcomingTasksNote() }
        }
    }
}

@Composable
private fun TasksHeader(state: MapUiState) {
    val total = state.quests.size
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)) {
        Text("18 GYM · CLUJ-NAPOCA", color = NeonMagenta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp)
        Text("Task-uri", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text("${state.completedCount}/$total săli completate", color = TextSecondary, fontSize = 15.sp)
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else state.completedCount.toFloat() / total },
            color = NeonCyan,
            trackColor = SheetBackground,
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
        )
        Text(
            text = "Stai ${formatDurationWords(state.dwellMode.requiredMillis)} într-o sală " +
                "(rază ${DEFAULT_QUEST_RADIUS_METERS.toInt()} m) și task-ul se completează automat." +
                if (state.dwellMode == DwellMode.DEMO) " (mod Demo)" else "",
            color = TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
        if (state.userLocation == null) {
            Text("Activează locația ca să vezi distanțele.", color = TextSecondary.copy(alpha = 0.7f), fontSize = 13.sp)
        }
        if (state.questSource == QuestSource.LOCAL_FALLBACK) {
            Text("Listă locală: Azure Maps nu e disponibil acum.", color = NeonMagenta.copy(alpha = 0.8f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun TaskCard(task: TaskItem, onClick: () -> Unit) {
    val style = task.status.style
    val statusLabel = task.dwellElapsedMillis
        ?.let { "${style.label} · ${formatElapsed(it)}" }
        ?: style.label
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SheetBackground)
            .border(1.dp, style.color.copy(alpha = style.borderAlpha), CardShape)
            .clickable(onClickLabel = "Arată pe hartă", onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = statusLabel,
                color = style.color,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .border(1.dp, style.color, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
            Spacer(Modifier.weight(1f))
            task.distanceMeters?.let {
                Text(formatDistance(it), color = TextSecondary, fontSize = 13.sp)
            }
        }
        Text(
            text = task.quest.title,
            color = if (task.status == QuestStatus.COMPLETED) TextSecondary else Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        if (task.quest.address.isNotBlank()) {
            Text(task.quest.address, color = TextSecondary, fontSize = 13.sp)
        }
        Text("Vezi pe hartă  →", color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun UpcomingTasksNote() {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .border(1.dp, TextSecondary.copy(alpha = 0.25f), CardShape)
            .padding(16.dp),
    ) {
        Text("În curând", color = NeonMagenta, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Task-uri noi vor veni direct de la server, potrivite preferințelor tale din Profil.",
            color = TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }
}

private data class StatusStyle(val label: String, val color: Color, val borderAlpha: Float)

private val QuestStatus.style: StatusStyle
    get() = when (this) {
        QuestStatus.ACTIVE -> StatusStyle("Activ", NeonCyan, 0.35f)
        QuestStatus.IN_PROGRESS -> StatusStyle("În curs", NeonMagenta, 1f)
        QuestStatus.COMPLETED -> StatusStyle("Completat ✓", NeonGreen, 0.3f)
    }

@Preview(showBackground = true, backgroundColor = 0xFF0A0A12, heightDp = 800)
@Composable
private fun TasksScreenPreview() {
    val gyms = ClujGymsFallback.gyms.mapIndexed { i, q -> if (i == 3) q.copy(isCompleted = true) else q }
    TasksScreen(
        state = MapUiState(
            quests = gyms,
            isLoading = false,
            userLocation = GeoPoint(46.7671, 23.6252),
            dwell = DwellProgress(gyms.first().id, elapsedMillis = 192_000, requiredMillis = DwellMode.REAL.requiredMillis),
        ),
        onTaskClick = {},
        onRetry = {},
    )
}
