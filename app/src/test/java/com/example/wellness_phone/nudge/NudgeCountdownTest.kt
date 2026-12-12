package com.example.wellness_phone.nudge

import com.example.wellness_phone.detection.FlagReason
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class NudgeCountdownTest {

    @Test
    fun plainOpenWaitsFiveSeconds() {
        assertEquals(Duration.ofSeconds(5), openAnywayCountdown(FlagReason.OPENED))
    }

    @Test
    fun everyRiskReasonWaitsFifteenSeconds() {
        val riskReasons = FlagReason.entries - FlagReason.OPENED

        riskReasons.forEach { assertEquals(Duration.ofSeconds(15), openAnywayCountdown(it)) }
    }

    @Test
    fun secondsLeftRoundUpAndStopAtZero() {
        assertEquals(15, secondsUntil(endMillis = 15_000, nowMillis = 0))
        assertEquals(5, secondsUntil(endMillis = 15_000, nowMillis = 10_001))
        assertEquals(1, secondsUntil(endMillis = 15_000, nowMillis = 14_999))
        assertEquals(0, secondsUntil(endMillis = 15_000, nowMillis = 15_000))
        assertEquals(0, secondsUntil(endMillis = 15_000, nowMillis = 20_000))
    }
}
