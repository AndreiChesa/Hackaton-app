package com.example.wellness_phone.monitor

import com.example.wellness_phone.data.UsageEventEntity
import com.example.wellness_phone.detection.UsageEvent
import com.example.wellness_phone.detection.UsageEventType
import java.time.Instant

// Raw UsageEvents.Event ids: several constants are newer than minSdk, and plain ints keep this testable on the JVM.
private const val ACTIVITY_RESUMED = 1
private const val ACTIVITY_PAUSED = 2
private const val SCREEN_INTERACTIVE = 15
private const val SCREEN_NON_INTERACTIVE = 16
private const val KEYGUARD_SHOWN = 17
private const val KEYGUARD_HIDDEN = 18

fun storedEventType(systemEventType: Int): UsageEventType? = when (systemEventType) {
    ACTIVITY_RESUMED -> UsageEventType.APP_FOREGROUND
    ACTIVITY_PAUSED -> UsageEventType.APP_BACKGROUND
    SCREEN_INTERACTIVE -> UsageEventType.SCREEN_ON
    SCREEN_NON_INTERACTIVE -> UsageEventType.SCREEN_OFF
    KEYGUARD_SHOWN -> UsageEventType.KEYGUARD_SHOWN
    KEYGUARD_HIDDEN -> UsageEventType.KEYGUARD_HIDDEN
    else -> null
}

fun toUsageEvent(systemEventType: Int, atMillis: Long, systemPackageName: String?): UsageEvent? {
    val type = storedEventType(systemEventType) ?: return null
    // The system reports screen and keyguard events under the "android" package; the table stores null for them.
    val packageName = if (type.isAppEvent()) systemPackageName else null
    return UsageEvent(Instant.ofEpochMilli(atMillis), type, packageName)
}

fun UsageEvent.toEntity(): UsageEventEntity =
    UsageEventEntity(atMillis = at.toEpochMilli(), type = type.name, packageName = packageName)

fun UsageEventEntity.toUsageEvent(): UsageEvent =
    UsageEvent(Instant.ofEpochMilli(atMillis), UsageEventType.valueOf(type), packageName)

private fun UsageEventType.isAppEvent(): Boolean =
    this == UsageEventType.APP_FOREGROUND || this == UsageEventType.APP_BACKGROUND
