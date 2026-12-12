package com.example.wellness_phone

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationIdsTest {

    @Test
    fun everyNotificationHasItsOwnId() {
        val ids = listOf(
            NotificationIds.MONITOR,
            NotificationIds.HEADS_UP,
            NotificationIds.PAUSE_SCREEN_FALLBACK,
            NotificationIds.WIND_DOWN,
        )

        assertEquals(ids.size, ids.toSet().size)
    }
}
