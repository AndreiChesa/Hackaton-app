package com.example.wellness_phone.ui.home

import com.example.wellness_phone.detection.RiskyWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek

class UsualHoursTest {

    private fun window(day: DayOfWeek, start: Int, peak: Double = 30.0) = RiskyWindow(day, start, start + 2, peak)

    private val weekdays = listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)

    @Test
    fun `nothing learned yet gives no usual hour`() {
        assertNull(usualHours(emptyList()))
    }

    @Test
    fun `the same hour on monday to friday is weekdays`() {
        val hours = usualHours(weekdays.map { window(it, 21) })

        assertEquals(UsualHours(21, UsualDays.WEEKDAYS, null), hours)
    }

    @Test
    fun `saturday and sunday are the weekend`() {
        val hours = usualHours(listOf(window(DayOfWeek.SATURDAY, 10), window(DayOfWeek.SUNDAY, 10)))

        assertEquals(UsualDays.WEEKENDS, hours?.days)
    }

    @Test
    fun `six or more days are most days`() {
        val hours = usualHours(DayOfWeek.entries.drop(1).map { window(it, 22) })

        assertEquals(UsualDays.MOST_DAYS, hours?.days)
    }

    @Test
    fun `a single window names its day`() {
        val hours = usualHours(listOf(window(DayOfWeek.FRIDAY, 23)))

        assertEquals(UsualHours(23, UsualDays.ONE_DAY, DayOfWeek.FRIDAY), hours)
    }

    @Test
    fun `the hour shared by most windows wins over a stronger single one`() {
        val windows = listOf(window(DayOfWeek.MONDAY, 21), window(DayOfWeek.TUESDAY, 21), window(DayOfWeek.SUNDAY, 14, peak = 90.0))

        assertEquals(21, usualHours(windows)?.startHour)
        assertEquals(UsualDays.SOME_DAYS, usualHours(windows)?.days)
    }

    @Test
    fun `a tie on count goes to the larger total peak`() {
        val windows = listOf(window(DayOfWeek.MONDAY, 13, peak = 10.0), window(DayOfWeek.MONDAY, 21, peak = 40.0))

        assertEquals(21, usualHours(windows)?.startHour)
    }
}
