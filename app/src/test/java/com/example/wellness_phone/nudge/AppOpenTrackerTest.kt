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

    @Test
    fun reopeningRightAfterLeavingAtThePauseScreenIsANewOpen() {
        opens.isNewOpen(APP_A, at("12:00"))
        opens.markLeft(APP_A, at("12:00:05"))

        assertTrue(opens.isNewOpen(APP_A, at("12:00:10")))
        assertFalse(opens.isNewOpen(APP_A, at("12:00:12")))
    }

    @Test
    fun theClosingAppStillInFrontForAMomentIsNotAReopen() {
        opens.isNewOpen(APP_A, at("12:00"))
        opens.markLeft(APP_A, at("12:00:05"))

        assertFalse(opens.isNewOpen(APP_A, at("12:00:06")))
        assertTrue(opens.isNewOpen(APP_A, at("12:00:08")))
    }

    @Test
    fun openAnywayKeepsTheMinuteOfQuiet() {
        opens.isNewOpen(APP_A, at("12:00"))
        opens.markLeft(APP_A, at("12:00:05"))
        opens.markSeen(APP_A, at("12:00:20"))

        assertFalse(opens.isNewOpen(APP_A, at("12:00:30")))
    }
}
