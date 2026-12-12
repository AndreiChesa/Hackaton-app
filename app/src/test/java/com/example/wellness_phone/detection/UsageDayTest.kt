package com.example.wellness_phone.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class UsageDayTest {

    @Test
    fun usageDayBeforeFourBelongsToPreviousDay() {
        assertEquals(at("04:00", day = 14), usageDayStart(at("03:59", day = 15), ZONE))
        assertEquals(at("04:00", day = 15), usageDayStart(at("04:00", day = 15), ZONE))
    }

    @Test
    fun windDownLastsUntilFour() {
        val windDown = LocalTime.of(22, 0)

        assertFalse(isAfterWindDown(at("21:59"), windDown, ZONE))
        assertTrue(isAfterWindDown(at("03:59", day = 15), windDown, ZONE))
        assertFalse(isAfterWindDown(at("04:00", day = 15), windDown, ZONE))
    }

    @Test
    fun windDownAfterMidnightStartsNextCalendarDay() {
        val windDown = LocalTime.of(0, 30)

        assertFalse(isAfterWindDown(at("23:00"), windDown, ZONE))
        assertTrue(isAfterWindDown(at("00:30", day = 15), windDown, ZONE))
    }
}
