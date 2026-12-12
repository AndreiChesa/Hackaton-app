package com.example.wellness_phone.nudge

import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.at
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppOpenTrackerTest {

    private val opens = AppOpenTracker()

    @Test
    fun openAfterAMinuteAwayIsNew() {
        assertTrue(opens.isNewOpen(APP_A, at("12:00")))
        assertFalse(opens.isNewOpen(APP_A, at("12:00:59")))
        assertTrue(opens.isNewOpen(APP_A, at("12:01:59")))
    }

    @Test
    fun lastSeenOnAMovedClockCountsAsAwayOnceTheClockGoesBack() {
        opens.isNewOpen(APP_A, at("21:01"))

        assertTrue(opens.isNewOpen(APP_A, at("10:00")))
    }
}
