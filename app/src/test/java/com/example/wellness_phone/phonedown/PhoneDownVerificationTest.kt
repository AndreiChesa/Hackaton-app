package com.example.wellness_phone.phonedown

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class PhoneDownVerificationTest {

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
}
