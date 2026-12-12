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
}
