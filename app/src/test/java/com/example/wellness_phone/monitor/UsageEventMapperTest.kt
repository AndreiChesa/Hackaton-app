package com.example.wellness_phone.monitor

import com.example.wellness_phone.data.UsageEventEntity
import com.example.wellness_phone.detection.UsageEvent
import com.example.wellness_phone.detection.UsageEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class UsageEventMapperTest {

    @Test
    fun mapsTheSixTrackedSystemTypes() {
        val expected = mapOf(
            1 to UsageEventType.APP_FOREGROUND,
            2 to UsageEventType.APP_BACKGROUND,
            15 to UsageEventType.SCREEN_ON,
            16 to UsageEventType.SCREEN_OFF,
            17 to UsageEventType.KEYGUARD_SHOWN,
            18 to UsageEventType.KEYGUARD_HIDDEN,
        )

        assertEquals(expected, expected.keys.associateWith { storedEventType(it) })
    }

    @Test
    fun ignoresOtherSystemTypes() {
        val ignored = listOf(0, 3, 5, 7, 10, 12, 19, 23, 26, 999)

        assertEquals(List(ignored.size) { null }, ignored.map { storedEventType(it) })
    }

    @Test
    fun appEventKeepsItsPackage() {
        val event = toUsageEvent(1, atMillis = 1_000, systemPackageName = "com.example.app")

        assertEquals(UsageEvent(Instant.ofEpochMilli(1_000), UsageEventType.APP_FOREGROUND, "com.example.app"), event)
    }

    @Test
    fun screenAndKeyguardEventsHaveNoPackage() {
        val screenOn = toUsageEvent(15, atMillis = 1_000, systemPackageName = "android")
        val keyguardShown = toUsageEvent(17, atMillis = 2_000, systemPackageName = "android")

        assertNull(screenOn?.packageName)
        assertNull(keyguardShown?.packageName)
    }

    @Test
    fun ignoredTypeGivesNoEvent() {
        assertNull(toUsageEvent(5, atMillis = 1_000, systemPackageName = "com.example.app"))
    }

    @Test
    fun entityStoresTheTypeName() {
        val event = UsageEvent(Instant.ofEpochMilli(5_000), UsageEventType.SCREEN_OFF, null)

        assertEquals(UsageEventEntity(atMillis = 5_000, type = "SCREEN_OFF", packageName = null), event.toEntity())
    }
}
