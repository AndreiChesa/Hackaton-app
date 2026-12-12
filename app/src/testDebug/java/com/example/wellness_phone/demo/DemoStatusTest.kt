package com.example.wellness_phone.demo

import org.junit.Assert.assertEquals
import org.junit.Test

class DemoStatusTest {

    @Test
    fun recordingIsOnlyPausedWhileTimeTravelIsOn() {
        assertEquals("Time travel: on (recording paused, pause screen still on)", timeTravelStatus(true))
        assertEquals("Time travel: off (recording usage)", timeTravelStatus(false))
    }

    @Test
    fun demoDataStatusSaysWhetherItIsLoaded() {
        assertEquals("Demo data: loaded", demoDataStatus(true))
        assertEquals("Demo data: not loaded", demoDataStatus(false))
    }
}
