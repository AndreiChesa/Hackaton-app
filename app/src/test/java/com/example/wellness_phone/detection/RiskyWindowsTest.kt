package com.example.wellness_phone.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek

class RiskyWindowsTest {

    private val mondayEvening = RiskyWindow(DayOfWeek.MONDAY, 21, 23, peakMinutes = 30.0)

    @Test
    fun activeSinceReturnsWindowStartInsideWindow() {
        assertEquals(at("21:00"), mondayEvening.activeSince(at("22:59"), ZONE))
    }

    @Test
    fun activeSinceIsNullOutsideWindow() {
        assertNull(mondayEvening.activeSince(at("20:59"), ZONE))
        assertNull(mondayEvening.activeSince(at("23:00"), ZONE))
        assertNull(mondayEvening.activeSince(at("21:30", day = 15), ZONE))
    }
}
