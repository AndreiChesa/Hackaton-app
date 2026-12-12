package com.example.wellness_phone.nudge

import com.example.wellness_phone.detection.at
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NudgeSnoozeTest {

    @Test
    fun breakSuppressesNudgesForSixMinutes() {
        val snooze = NudgeSnooze()
        assertFalse(snooze.isActive(at("12:00")))

        snooze.startBreak(at("12:00"))

        assertTrue(snooze.isActive(at("12:05:59")))
        assertFalse(snooze.isActive(at("12:06")))
    }
}
