package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.detection.RiskyWindow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY

class UsualWindowsTextTest {

    private fun window(day: DayOfWeek, start: Int = 21, end: Int = 23) = RiskyWindow(day, start, end, 20.0)

    @Test
    fun weekdaysWithTheSameHoursMergeIntoOneRange() {
        val windows = listOf(FRIDAY, MONDAY, WEDNESDAY, TUESDAY, THURSDAY).map { window(it) }

        assertEquals("Mon to Fri 21:00–23:00", usualWindowsText(windows))
    }

    @Test
    fun differentHoursAreSeparateEntriesInWeekOrder() {
        val windows = listOf(window(SATURDAY, 22, 24), window(MONDAY), window(TUESDAY))

        assertEquals("Mon and Tue 21:00–23:00; Sat 22:00–00:00", usualWindowsText(windows))
    }

    @Test
    fun theSameDayIsOrderedByStartHour() {
        val windows = listOf(window(MONDAY, 21, 22), window(MONDAY, 13, 14))

        assertEquals("Mon 13:00–14:00; Mon 21:00–22:00", usualWindowsText(windows))
    }

    @Test
    fun aGapSplitsTheRange() {
        assertEquals("Mon to Wed and Fri", daysText(listOf(MONDAY, TUESDAY, WEDNESDAY, FRIDAY)))
        assertEquals("Mon, Wed and Sun", daysText(listOf(SUNDAY, WEDNESDAY, MONDAY)))
    }

    @Test
    fun aWindowEndingAtMidnightEndsAt0000() {
        assertEquals("22:00–00:00", hourRangeText(22, 24))
    }

    @Test
    fun noWindowsGiveAnEmptyText() {
        assertEquals("", usualWindowsText(emptyList()))
    }
}
