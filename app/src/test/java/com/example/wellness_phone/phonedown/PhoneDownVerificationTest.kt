package com.example.wellness_phone.phonedown

import com.example.wellness_phone.detection.UsageEventType.KEYGUARD_HIDDEN
import com.example.wellness_phone.detection.UsageEventType.KEYGUARD_SHOWN
import com.example.wellness_phone.detection.UsageEventType.SCREEN_OFF
import com.example.wellness_phone.detection.UsageEventType.SCREEN_ON
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.detection.event
import com.example.wellness_phone.phonedown.PhoneDownResult.CONFIRMED
import com.example.wellness_phone.phonedown.PhoneDownResult.IN_PROGRESS
import com.example.wellness_phone.phonedown.PhoneDownResult.NOT_CONFIRMED
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class PhoneDownVerificationTest {
    private val session = PhoneDownSession(at("10:00"), Duration.ofMinutes(25))

    @Test
    fun demoModeShortensSessionToFifteenSeconds() {
        assertEquals(Duration.ofSeconds(15), sessionLength(Duration.ofMinutes(25), demoMode = true))
    }

    @Test
    fun withoutDemoModeSessionKeepsChosenLength() {
        assertEquals(Duration.ofMinutes(25), sessionLength(Duration.ofMinutes(25), demoMode = false))
    }

    @Test
    fun demoModeNeverMakesSessionLonger() {
        assertEquals(Duration.ofSeconds(10), sessionLength(Duration.ofSeconds(10), demoMode = true))
    }

    @Test
    fun lockedForWholeLengthIsConfirmed() {
        val events = listOf(event(KEYGUARD_SHOWN, "10:00:10"))

        assertEquals(CONFIRMED, verifyPhoneDown(session, events, at("10:30")))
    }

    @Test
    fun unlockingExactlyAtTheEndIsConfirmed() {
        val events = listOf(event(KEYGUARD_SHOWN, "10:00:10"), event(KEYGUARD_HIDDEN, "10:25:10"))

        assertEquals(CONFIRMED, verifyPhoneDown(session, events, at("10:25:10")))
    }

    @Test
    fun unlockingBeforeTheEndIsNotConfirmedRightAway() {
        val events = listOf(event(KEYGUARD_SHOWN, "10:00:10"), event(KEYGUARD_HIDDEN, "10:25:09"))

        assertEquals(NOT_CONFIRMED, verifyPhoneDown(session, events, at("10:25:09")))
    }

    @Test
    fun unlockingAndLockingAgainIsNotConfirmed() {
        val events = listOf(
            event(KEYGUARD_SHOWN, "10:00:10"),
            event(KEYGUARD_HIDDEN, "10:05"),
            event(KEYGUARD_SHOWN, "10:05:05"),
        )

        assertEquals(NOT_CONFIRMED, verifyPhoneDown(session, events, at("10:40")))
    }

    @Test
    fun stillLockedBeforeTheEndIsInProgress() {
        val events = listOf(event(KEYGUARD_SHOWN, "10:00:10"))

        assertEquals(IN_PROGRESS, verifyPhoneDown(session, events, at("10:20")))
    }

    @Test
    fun notLockedYetWithinGraceIsInProgress() {
        assertEquals(IN_PROGRESS, verifyPhoneDown(session, emptyList(), at("10:00:20")))
    }

    @Test
    fun notLockedWithinGraceIsNotConfirmed() {
        assertEquals(NOT_CONFIRMED, verifyPhoneDown(session, emptyList(), at("10:00:31")))
    }

    @Test
    fun lockingAfterGraceIsNotConfirmed() {
        val events = listOf(event(KEYGUARD_SHOWN, "10:00:31"))

        assertEquals(NOT_CONFIRMED, verifyPhoneDown(session, events, at("10:30")))
    }

    @Test
    fun lockingExactlyAtGraceEndCounts() {
        val events = listOf(event(KEYGUARD_SHOWN, "10:00:30"))

        assertEquals(CONFIRMED, verifyPhoneDown(session, events, at("10:25:30")))
    }

    @Test
    fun lockBeforeTheSessionIsIgnored() {
        val events = listOf(event(KEYGUARD_SHOWN, "09:50"), event(KEYGUARD_HIDDEN, "09:59:50"))

        assertEquals(NOT_CONFIRMED, verifyPhoneDown(session, events, at("10:30")))
    }

    @Test
    fun glancingAtLockScreenKeepsSessionGoing() {
        val events = listOf(
            event(KEYGUARD_SHOWN, "10:00:10"),
            event(SCREEN_OFF, "10:00:11"),
            event(SCREEN_ON, "10:10"),
            event(SCREEN_OFF, "10:10:05"),
        )

        assertEquals(CONFIRMED, verifyPhoneDown(session, events, at("10:30")))
    }

    @Test
    fun unsortedEventsAreOrderedByTime() {
        val events = listOf(event(KEYGUARD_HIDDEN, "10:05"), event(KEYGUARD_SHOWN, "10:00:10"))

        assertEquals(NOT_CONFIRMED, verifyPhoneDown(session, events, at("10:30")))
    }

    @Test
    fun fifteenSecondDemoSession() {
        val demoSession = PhoneDownSession(at("10:00"), sessionLength(Duration.ofMinutes(25), demoMode = true))
        val locked = listOf(event(KEYGUARD_SHOWN, "10:00:03"))
        val unlockedAfterFifteenSeconds = locked + event(KEYGUARD_HIDDEN, "10:00:18")

        assertEquals(IN_PROGRESS, verifyPhoneDown(demoSession, locked, at("10:00:10")))
        assertEquals(CONFIRMED, verifyPhoneDown(demoSession, unlockedAfterFifteenSeconds, at("10:00:18")))
    }
}
