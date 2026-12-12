package com.example.wellness_phone.spike

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeTravelStatusTest {

    @Test
    fun recordingIsOnlyPausedWhileTimeTravelIsOn() {
        assertEquals("Time travel: on (recording paused, pause screen still on)", timeTravelStatus(true))
        assertEquals("Time travel: off (recording usage)", timeTravelStatus(false))
    }
}
