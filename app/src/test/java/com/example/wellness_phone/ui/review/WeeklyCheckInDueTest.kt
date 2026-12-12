package com.example.wellness_phone.ui.review

import com.example.wellness_phone.data.WeeklyCheckInEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeeklyCheckInDueTest {

    private val monday = LocalDate.of(2026, 12, 7)
    private val saturday = monday.plusDays(5)
    private val sunday = monday.plusDays(6)

    @Test
    fun dueOnSundayWhileThisWeeksCheckInIsMissing() {
        assertTrue(isWeeklyCheckInDue(sunday, listOf(checkIn(monday.minusWeeks(1)))))
    }

    @Test
    fun notDueBeforeSunday() {
        assertFalse(isWeeklyCheckInDue(saturday, emptyList()))
        assertFalse(isWeeklyCheckInDue(monday, emptyList()))
    }

    @Test
    fun notDueOnceThisWeeksCheckInIsSaved() {
        assertFalse(isWeeklyCheckInDue(sunday, listOf(checkIn(monday))))
    }

    private fun checkIn(weekStart: LocalDate) = WeeklyCheckInEntity(
        weekStart = weekStart.toString(),
        feltControl = 3,
        focus = 3,
        nightsSleepDelayed = 1,
        weekMood = 4,
        offlineSatisfaction = 4,
        ifThenPlan = null,
        answeredAtMillis = 0,
    )
}
