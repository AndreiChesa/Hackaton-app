package com.example.wellness_phone.monitor

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import com.example.wellness_phone.detection.UsageEvent
import java.time.Instant

// Thin adapter over the system API; the mapping itself lives in UsageEventMapper so it can be tested on the JVM.
fun UsageStatsManager.readTrackedEvents(from: Instant, to: Instant): List<UsageEvent> {
    val systemEvents = queryEvents(from.toEpochMilli(), to.toEpochMilli()) ?: return emptyList()
    val event = UsageEvents.Event()
    val tracked = mutableListOf<UsageEvent>()
    while (systemEvents.getNextEvent(event)) {
        toUsageEvent(event.eventType, event.timeStamp, event.packageName)?.let(tracked::add)
    }
    return tracked
}
