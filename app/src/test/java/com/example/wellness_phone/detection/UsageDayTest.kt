package com.example.wellness_phone.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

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

    // Wind-down runs from bedtime minus the lead until the next 04:00; day 14 is the first day, 15 the next.
    @Test
    fun windDownWindowForAnyBedtime() {
        assertFalse(isAfterWindDown(at("22:29"), windDownFor(LocalTime.of(23, 30)), ZONE))
        assertFalse(isAfterWindDown(at("04:00", day = 15), windDownFor(LocalTime.of(23, 30)), ZONE))
        assertWindow(bedtime = "23:30", from = at("22:30"), until = at("04:00", day = 15))
        assertWindow(bedtime = "12:00", from = at("11:00"), until = at("04:00", day = 15))
        assertWindow(bedtime = "01:00", from = at("00:00", day = 15), until = at("04:00", day = 15))
        assertWindow(bedtime = "03:30", from = at("02:30", day = 15), until = at("04:00", day = 15))
        assertWindow(bedtime = "04:30", from = at("03:30", day = 15), until = at("04:00", day = 15))
        assertWindow(bedtime = "05:00", from = at("04:00"), until = at("04:00", day = 15))
    }

    @Test
    fun middayWindDownHoldsJustAfterMidnightAndStopsAtFour() {
        val windDown = LocalTime.of(11, 0)

        assertEquals(at("11:00"), windDownSince(at("00:05", day = 15), windDown, ZONE))
        assertFalse(isAfterWindDown(at("10:59", day = 15), windDown, ZONE))
        assertEquals(at("11:00", day = 15), windDownSince(at("11:00", day = 15), windDown, ZONE))
    }

    @Test
    fun windDownFollowsTheZoneItIsAskedIn() {
        val windDown = LocalTime.of(11, 0)
        val elevenInLondon = at("13:00")

        assertTrue(isAfterWindDown(elevenInLondon, windDown, ZONE))
        assertFalse(isAfterWindDown(elevenInLondon.minusSeconds(60), windDown, ZoneId.of("Europe/London")))
        assertTrue(isAfterWindDown(elevenInLondon, windDown, ZoneId.of("Europe/London")))
    }

    private fun assertWindow(bedtime: String, from: Instant, until: Instant) {
        val windDown = windDownFor(LocalTime.parse(bedtime))
        val oneMinute = Duration.ofMinutes(1)
        // Just before and at the end the phone is outside this window; with a 04:00 start it is in the day before's or after's.
        assertNotEquals("$bedtime before", from, windDownSince(from.minus(oneMinute), windDown, ZONE))
        assertEquals("$bedtime start", from, windDownSince(from, windDown, ZONE))
        assertEquals("$bedtime last minute", from, windDownSince(until.minus(oneMinute), windDown, ZONE))
        assertNotEquals("$bedtime end", from, windDownSince(until, windDown, ZONE))
    }
}
