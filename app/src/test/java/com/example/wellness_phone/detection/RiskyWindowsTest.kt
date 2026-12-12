package com.example.wellness_phone.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class RiskyWindowsTest {

    private val mondayEvening = RiskyWindow(DayOfWeek.MONDAY, 21, 23, peakMinutes = 30.0)

    @Test
    fun activeSinceReturnsWindowStartInsideWindow() {
        assertEquals(at("21:00"), mondayEvening.activeSince(at("22:59"), ZONE))
    }

    @Test
    fun activeSinceIsNullOutsideWindow() {
        assertNull(mondayEvening.activeSince(at("20:59"), ZONE))
        assertNull(mondayEvening.activeSince(at("23:00"), ZONE))
        assertNull(mondayEvening.activeSince(at("21:30", day = 15), ZONE))
    }

    private fun gridOf(vararg cells: Pair<Pair<DayOfWeek, Int>, Double>) = RiskGrid(mapOf(*cells))

    @Test
    fun cellAtThresholdIsRiskyAndJustBelowIsNot() {
        val grid = gridOf((DayOfWeek.MONDAY to 20) to 15.0, (DayOfWeek.MONDAY to 22) to 14.99)

        assertEquals(listOf(RiskyWindow(DayOfWeek.MONDAY, 20, 21, 15.0)), topRiskyWindows(grid))
    }

    @Test
    fun adjacentHoursMergeWithPeakOfTheStretch() {
        val grid = gridOf((DayOfWeek.MONDAY to 20) to 16.0, (DayOfWeek.MONDAY to 21) to 40.0, (DayOfWeek.MONDAY to 22) to 20.0)

        assertEquals(listOf(RiskyWindow(DayOfWeek.MONDAY, 20, 23, 40.0)), topRiskyWindows(grid))
    }

    @Test
    fun hoursWithAGapDoNotMerge() {
        val grid = gridOf((DayOfWeek.MONDAY to 20) to 30.0, (DayOfWeek.MONDAY to 22) to 20.0)

        assertEquals(2, topRiskyWindows(grid).size)
    }

    @Test
    fun windowsDoNotMergeAcrossMidnight() {
        val grid = gridOf((DayOfWeek.MONDAY to 23) to 30.0, (DayOfWeek.TUESDAY to 0) to 20.0)

        assertEquals(
            listOf(RiskyWindow(DayOfWeek.MONDAY, 23, 24, 30.0), RiskyWindow(DayOfWeek.TUESDAY, 0, 1, 20.0)),
            topRiskyWindows(grid),
        )
    }

    @Test
    fun emptyGridHasNoWindows() {
        assertEquals(emptyList<RiskyWindow>(), topRiskyWindows(RiskGrid()))
    }

    @Test
    fun capKeepsFiveWindowsRankedByPeakThenDayThenHour() {
        val grid = gridOf(
            (DayOfWeek.WEDNESDAY to 10) to 20.0,
            (DayOfWeek.TUESDAY to 12) to 20.0,
            (DayOfWeek.TUESDAY to 8) to 20.0,
            (DayOfWeek.MONDAY to 18) to 20.0,
            (DayOfWeek.FRIDAY to 9) to 20.0,
            (DayOfWeek.SUNDAY to 9) to 50.0,
            (DayOfWeek.THURSDAY to 9) to 16.0,
        )

        val windows = topRiskyWindows(grid)

        assertEquals(
            listOf(
                DayOfWeek.SUNDAY to 9, DayOfWeek.MONDAY to 18, DayOfWeek.TUESDAY to 8,
                DayOfWeek.TUESDAY to 12, DayOfWeek.WEDNESDAY to 10,
            ),
            windows.map { it.day to it.startHour },
        )
    }

    @Test
    fun nextStartIsLaterTodayWhenWindowHasNotStarted() {
        assertEquals(at("21:00"), mondayEvening.nextStart(at("09:00"), ZONE))
    }

    @Test
    fun nextStartIsNextWeekInsideOrAfterWindow() {
        assertEquals(at("21:00", day = 21), mondayEvening.nextStart(at("21:00"), ZONE))
        assertEquals(at("21:00", day = 21), mondayEvening.nextStart(at("22:00"), ZONE))
    }

    @Test
    fun nextStartWrapsFromSundayToMonday() {
        val mondayMidnight = RiskyWindow(DayOfWeek.MONDAY, 0, 2, peakMinutes = 20.0)

        assertEquals(at("00:00", day = 21), mondayMidnight.nextStart(at("23:30", day = 20), ZONE))
    }

    @Test
    fun nextStartWrapsFromMondayToSunday() {
        val sundayEvening = RiskyWindow(DayOfWeek.SUNDAY, 21, 23, peakMinutes = 20.0)

        assertEquals(at("21:00", day = 20), sundayEvening.nextStart(at("09:00"), ZONE))
    }

    @Test
    fun nextStartKeepsLocalHourAcrossDstChange() {
        val sundayMorning = RiskyWindow(DayOfWeek.SUNDAY, 10, 11, peakMinutes = 20.0)
        val saturdayNoon = LocalDateTime.of(2026, 10, 24, 12, 0).atZone(ZONE).toInstant()

        val expected = LocalDateTime.of(2026, 10, 25, 10, 0).atZone(ZONE).toInstant()
        assertEquals(expected, sundayMorning.nextStart(saturdayNoon, ZONE))
    }

    @Test
    fun activeSinceWorksForWindowEndingAtMidnight() {
        val sundayLate = RiskyWindow(DayOfWeek.SUNDAY, 23, 24, peakMinutes = 20.0)

        assertEquals(at("23:00", day = 20), sundayLate.activeSince(at("23:59", day = 20), ZONE))
        assertNull(sundayLate.activeSince(at("00:00", day = 21), ZONE))
    }
}
