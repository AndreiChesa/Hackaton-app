package com.example.wellness_phone.headsup

import android.content.res.Resources
import com.example.wellness_phone.R
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.nextStart
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class DueHeadsUp(val window: RiskyWindow, val start: Instant)

/** The window whose start is within [DetectionThresholds.HEADS_UP_LEAD] from [now] and not yet handled, else null. */
fun dueHeadsUp(windows: List<RiskyWindow>, now: Instant, zone: ZoneId, handledStarts: Set<Long>): DueHeadsUp? =
    windows
        .map { DueHeadsUp(it, it.nextStart(now, zone)) }
        .filter { it.start.toEpochMilli() !in handledStarts }
        .filter { it.start.minus(DetectionThresholds.HEADS_UP_LEAD) <= now }
        .minByOrNull { it.start }

private const val ROUND_TO_MINUTES = 5
private val hourFormat = DateTimeFormatter.ofPattern("HH:mm")

fun headsUpText(res: Resources, window: RiskyWindow): String {
    val minutes = maxOf(ROUND_TO_MINUTES, Math.round(window.peakMinutes / ROUND_TO_MINUTES).toInt() * ROUND_TO_MINUTES)
    val from = LocalTime.of(window.startHour, 0).format(hourFormat)
    val to = LocalTime.of(window.endHourExclusive % 24, 0).format(hourFormat)
    return res.getString(R.string.heads_up_text, minutes, from, to)
}
