package com.example.wellness_phone.streak

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakTextTest {

    @Test
    fun progressShowsActiveDaysAgainstTheTarget() {
        assertEquals("3 of 5 days", weekProgressText(3, 5))
        assertEquals("4 of 6 days", weekProgressText(4, 6))
    }

    @Test
    fun freshStartNamesTheBestStreak() {
        assertEquals("Week 1 of a new streak. Your best: 6 weeks", freshStartText(6))
    }

    @Test
    fun oneWeekIsSingular() {
        assertEquals("1 week", weeksText(1))
        assertEquals("2 weeks", weeksText(2))
    }
}
