package com.example.wellness_phone.streak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun headlineShowsTheRunningStreak() {
        assertEquals("Streak: 4 weeks", streakHeadline(summary(currentWeeks = 4, bestWeeks = 4)))
    }

    @Test
    fun headlineShowsAFreshStartWithTheBest() {
        val freshStart = summary(currentWeeks = 0, bestWeeks = 6, isFreshStart = true)

        assertEquals("Week 1 of a new streak. Your best: 6 weeks", streakHeadline(freshStart))
    }

    @Test
    fun headlineBeforeAnyStreakSaysHowOneStarts() {
        assertEquals("A week with 5 active days starts your streak.", streakHeadline(summary()))
    }

    @Test
    fun thisWeekShowsProgressAgainstItsTarget() {
        assertEquals("This week: 3 of 5 days", thisWeekText(summary(thisWeekActiveDays = 3)))
    }

    @Test
    fun aRepairWeekSaysSixDaysKeepTheStreakGoing() {
        val repairWeek = summary(currentWeeks = 4, bestWeeks = 4, thisWeekActiveDays = 2, thisWeekTarget = 6)

        assertEquals(
            "Last week had fewer active days. With 6 this week, your streak of 4 weeks keeps going.",
            repairText(repairWeek),
        )
    }

    @Test
    fun noRepairTextOnceRepairedOrInANormalWeek() {
        assertNull(repairText(summary(currentWeeks = 6, bestWeeks = 6, thisWeekActiveDays = 6, thisWeekTarget = 6)))
        assertNull(repairText(summary(currentWeeks = 4, bestWeeks = 4, thisWeekActiveDays = 2)))
    }

    @Test
    fun progressSoFarShowsTheBestAndTotal() {
        assertEquals(
            "Best streak: 6 weeks · 42 active days so far",
            progressSoFarText(summary(currentWeeks = 2, bestWeeks = 6, totalActiveDays = 42)),
        )
        assertEquals("Best streak: 1 week · 1 active day so far", progressSoFarText(summary(bestWeeks = 1, totalActiveDays = 1)))
    }

    @Test
    fun progressSoFarBeforeAnyStreakShowsOnlyActiveDays() {
        assertEquals("3 active days so far", progressSoFarText(summary(totalActiveDays = 3)))
        assertNull(progressSoFarText(summary()))
    }

    private fun summary(
        currentWeeks: Int = 0,
        bestWeeks: Int = 0,
        totalActiveDays: Int = 0,
        thisWeekActiveDays: Int = 0,
        thisWeekTarget: Int = 5,
        isFreshStart: Boolean = false,
    ) = StreakSummary(currentWeeks, bestWeeks, totalActiveDays, thisWeekActiveDays, thisWeekTarget, isFreshStart, emptyList())
}
