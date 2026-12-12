package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalTime

class NextPassTest {
    private val windDown = LocalTime.of(22, 30)

    private fun wait(time: String) = untilNextPass(at(time), windDown, ZONE)

    @Test
    fun waitsTheIntervalWhenNoBoundaryIsNear() = assertEquals(Duration.ofMinutes(1), wait("12:10"))

    @Test
    fun passesExactlyWhenWindDownStarts() = assertEquals(Duration.ofSeconds(15), wait("22:29:45"))

    @Test
    fun passesExactlyOnTheHourWhenUsualHoursBegin() = assertEquals(Duration.ofSeconds(5), wait("18:59:55"))

    @Test
    fun aPassOnTheBoundaryWaitsForTheNextOne() = assertEquals(Duration.ofMinutes(1), wait("22:30"))
}
