package com.example.wellness_phone.monitor

import java.time.Duration
import java.time.Instant

// A backfill or a long gap is read one day at a time, so a week of events is never held in memory at once.
private val MAX_POLL_WINDOW: Duration = Duration.ofDays(1)

data class PollWindow(val from: Instant, val to: Instant)

fun pollWindows(from: Instant, to: Instant): List<PollWindow> {
    val windows = mutableListOf<PollWindow>()
    var start = from
    while (start < to) {
        val end = minOf(start.plus(MAX_POLL_WINDOW), to)
        windows += PollWindow(start, end)
        start = end
    }
    return windows
}
