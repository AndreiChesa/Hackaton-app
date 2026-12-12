package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.detection.RiskyWindow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY

class RiskHeatGridTest {

    @Test
    fun anHourWithNoMinutesIsTheLightestShade() {
        assertEquals(0, heatLevel(0.0))
        assertEquals(0, heatLevel(0.9))
    }

    @Test
    fun eachStepMakesTheCellOneShadeDarker() {
        assertEquals(1, heatLevel(1.0))
        assertEquals(1, heatLevel(4.9))
        assertEquals(2, heatLevel(5.0))
        assertEquals(2, heatLevel(14.9))
        assertEquals(3, heatLevel(15.0))
        assertEquals(3, heatLevel(29.9))
        assertEquals(4, heatLevel(30.0))
        assertEquals(4, heatLevel(60.0))
    }

    @Test
    fun aWindowOutlinesEachOfItsHours() {
        val windows = listOf(RiskyWindow(MONDAY, 21, 23, 34.0), RiskyWindow(FRIDAY, 13, 14, 16.0))

        assertEquals(setOf(MONDAY to 21, MONDAY to 22, FRIDAY to 13), riskyCells(windows))
    }

    @Test
    fun noWindowsOutlineNothing() {
        assertEquals(emptySet<Any>(), riskyCells(emptyList()))
    }

    @Test
    fun windowTextNamesTheDayAndHours() {
        assertEquals("Mon 21:00–23:00", riskyWindowText(RiskyWindow(MONDAY, 21, 23, 34.0)))
    }

    @Test
    fun aWindowEndingAtMidnightEndsAt0000() {
        assertEquals("Sun 22:00–00:00", riskyWindowText(RiskyWindow(SUNDAY, 22, 24, 20.0)))
    }
}
