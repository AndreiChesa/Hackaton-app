package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class DuskHourTest {

    private val windDown = LocalTime.of(22, 30)

    @Test
    fun falseBeforeTheHourBeforeWindDown() {
        assertFalse(isDuskHour(at("21:29"), windDown, ZONE))
    }

    @Test
    fun trueFromOneHourBeforeWindDown() {
        assertTrue(isDuskHour(at("21:30"), windDown, ZONE))
        assertTrue(isDuskHour(at("22:29"), windDown, ZONE))
    }

    @Test
    fun falseOnceWindDownHasStarted() {
        assertFalse(isDuskHour(at("22:30"), windDown, ZONE))
        assertFalse(isDuskHour(at("02:00", day = 15), windDown, ZONE))
    }

    @Test
    fun windDownAfterMidnightIsReachedAcrossMidnight() {
        val lateWindDown = LocalTime.of(0, 15)

        assertTrue(isDuskHour(at("23:30"), lateWindDown, ZONE))
        assertFalse(isDuskHour(at("00:15", day = 15), lateWindDown, ZONE))
    }

    @Test
    fun morningWindDownHasItsDuskHourJustBefore() {
        assertFalse(isDuskHour(at("07:59"), LocalTime.of(9, 0), ZONE))
        assertTrue(isDuskHour(at("08:30"), LocalTime.of(9, 0), ZONE))
        assertFalse(isDuskHour(at("09:00"), LocalTime.of(9, 0), ZONE))
    }
}
