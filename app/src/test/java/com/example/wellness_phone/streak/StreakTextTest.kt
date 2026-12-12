package com.example.wellness_phone.streak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreakTextTest {

    @Test
    fun headlineShowsTheRunningStreak() {
        assertEquals(StreakHeadline.Running(4), streakHeadline(summary(currentWeeks = 4, bestWeeks = 4)))
    }

    @Test
    fun headlineShowsAFreshStartWithTheBest() {
        val freshStart = summary(currentWeeks = 0, bestWeeks = 6, isFreshStart = true)

        assertEquals(StreakHeadline.FreshStart(6), streakHeadline(freshStart))
    }

    @Test
    fun headlineBeforeAnyStreakSaysHowOneStarts() {
        assertEquals(StreakHeadline.NotStarted(5), streakHeadline(summary()))
    }

    @Test
    fun aRepairWeekSaysSixDaysKeepTheStreakGoing() {
        val repairWeek = summary(currentWeeks = 4, bestWeeks = 4, thisWeekActiveDays = 2, thisWeekTarget = 6)

        assertEquals(RepairNote(activeDaysNeeded = 6, currentWeeks = 4), repairNote(repairWeek))
    }

    @Test
    fun noRepairNoteOnceRepairedOrInANormalWeek() {
        assertNull(repairNote(summary(currentWeeks = 6, bestWeeks = 6, thisWeekActiveDays = 6, thisWeekTarget = 6)))
        assertNull(repairNote(summary(currentWeeks = 4, bestWeeks = 4, thisWeekActiveDays = 2)))
    }

    @Test
    fun progressSoFarShowsTheBestAndTotal() {
        assertEquals(ProgressSoFar(6, 42), progressSoFar(summary(currentWeeks = 2, bestWeeks = 6, totalActiveDays = 42)))
        assertEquals(ProgressSoFar(1, 1), progressSoFar(summary(bestWeeks = 1, totalActiveDays = 1)))
    }

    @Test
    fun progressSoFarBeforeAnyStreakHasNoBest() {
        assertEquals(ProgressSoFar(0, 3), progressSoFar(summary(totalActiveDays = 3)))
        assertNull(progressSoFar(summary()))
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
