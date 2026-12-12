package com.example.wellness_phone.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.HOURS_PER_DAY
import com.example.wellness_phone.detection.RiskGrid
import com.example.wellness_phone.detection.RiskyWindow
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val MAX_HEAT_LEVEL = ProfileThresholds.HEAT_STEPS_MINUTES.size
private const val HOURS_PER_LABEL = 6
private val DAY_LABEL_WIDTH = 36.dp
private val CELL_GAP = 1.dp
// A wider dark gap inside the outline keeps a risky cell framed even when grayscale makes outline and fill alike.
private val RISKY_OUTLINE_WIDTH = 1.5.dp
private val RISKY_INNER_GAP = 2.dp
private val hourFormat = DateTimeFormatter.ofPattern("HH:mm")

fun heatLevel(minutes: Double): Int = ProfileThresholds.HEAT_STEPS_MINUTES.count { minutes >= it }

fun riskyCells(windows: List<RiskyWindow>): Set<Pair<DayOfWeek, Int>> =
    windows.flatMap { window -> (window.startHour until window.endHourExclusive).map { window.day to it } }.toSet()

fun riskyWindowText(window: RiskyWindow): String {
    val from = LocalTime.of(window.startHour, 0).format(hourFormat)
    val to = LocalTime.of(window.endHourExclusive % HOURS_PER_DAY, 0).format(hourFormat)
    return "${dayLabel(window.day)} $from–$to"
}

private fun dayLabel(day: DayOfWeek): String = day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

@Composable
fun RiskHeatGrid(grid: RiskGrid, windows: List<RiskyWindow>, modifier: Modifier = Modifier) {
    val risky = riskyCells(windows)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            pluralStringResource(R.plurals.profile_grid_text, DetectionThresholds.GRID_WEEKS, DetectionThresholds.GRID_WEEKS),
            style = MaterialTheme.typography.bodyMedium,
        )
        Column {
            HourLabels()
            DayOfWeek.entries.forEach { day -> DayRow(day, grid, risky) }
        }
        HeatLegend()
        WindowsSummary(windows)
    }
}

@Composable
private fun HourLabels() {
    Row {
        Spacer(Modifier.width(DAY_LABEL_WIDTH))
        for (hour in 0 until HOURS_PER_DAY step HOURS_PER_LABEL) {
            Text(hour.toString(), Modifier.weight(HOURS_PER_LABEL.toFloat()), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DayRow(day: DayOfWeek, grid: RiskGrid, risky: Set<Pair<DayOfWeek, Int>>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(dayLabel(day), Modifier.width(DAY_LABEL_WIDTH), style = MaterialTheme.typography.labelSmall)
        for (hour in 0 until HOURS_PER_DAY) {
            HeatCell(heatLevel(grid.minutesAt(day, hour)), (day to hour) in risky, Modifier.weight(1f).aspectRatio(1f))
        }
    }
}

@Composable
private fun HeatCell(level: Int, risky: Boolean, modifier: Modifier = Modifier) {
    val outline = if (risky) Modifier.border(RISKY_OUTLINE_WIDTH, MaterialTheme.colorScheme.tertiary) else Modifier
    val gap = if (risky) RISKY_INNER_GAP else CELL_GAP
    Box(modifier.then(outline).padding(gap).background(heatColor(level)))
}

// One warm-neutral-to-sage ramp: each step is also lighter, so the shades still order themselves in grayscale.
@Composable
private fun heatColor(level: Int): Color =
    lerp(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.primary, level.toFloat() / MAX_HEAT_LEVEL)

@Composable
private fun HeatLegend() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.profile_grid_fewer), style = MaterialTheme.typography.labelSmall)
        for (level in 0..MAX_HEAT_LEVEL) {
            HeatCell(level, risky = false, modifier = Modifier.size(12.dp))
        }
        Text(stringResource(R.string.profile_grid_more), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun WindowsSummary(windows: List<RiskyWindow>) {
    val text = if (windows.isEmpty()) {
        stringResource(R.string.profile_grid_no_windows)
    } else {
        stringResource(R.string.profile_grid_windows, windows.joinToString { riskyWindowText(it) })
    }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}
