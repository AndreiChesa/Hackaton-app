package com.example.wellness_phone.streak

import com.example.wellness_phone.data.StreakWeekStatus.COUNTED
import com.example.wellness_phone.data.StreakWeekStatus.REPAIRED
import com.example.wellness_phone.data.StreakWeekStatus.SHORT
import com.example.wellness_phone.detection.ZONE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class WeeklyStreakTest {

    @Test
    fun noCompletionsGiveAnEmptyStreak() {
        val expected = StreakSummary(
            currentWeeks = 0,
            bestWeeks = 0,
            totalActiveDays = 0,
            thisWeekActiveDays = 0,
            thisWeekTarget = 5,
            isFreshStart = false,
            finishedWeeks = emptyList(),
        )

        assertEquals(expected, streakOn(week(1), emptyList()))
    }

    @Test
    fun fiveActiveDaysCountTheWeek() {
        val streak = streakOn(week(2), activeDays(week(1), 5))

        assertEquals(1, streak.currentWeeks)
        assertEquals(listOf(StreakWeek(week(1), 5, COUNTED)), streak.finishedWeeks)
    }

    @Test
    fun weekCountsOnItsFifthActiveDay() {
        val completions = activeDays(week(1), 5) + activeDays(week(2), 5)

        assertEquals(1, streakOn(week(2).plusDays(3), completions).currentWeeks)
        assertEquals(2, streakOn(week(2).plusDays(4), completions).currentWeeks)
    }

    @Test
    fun shortWeekKeepsTheStreakWhileTheNextWeekCanRepairIt() {
        val streak = streakOn(week(3), activeDays(week(1), 5) + activeDays(week(2), 4))

        assertEquals(1, streak.currentWeeks)
        assertEquals(6, streak.thisWeekTarget)
        assertFalse(streak.isFreshStart)
        assertEquals(StreakWeek(week(2), 4, SHORT), streak.finishedWeeks.last())
    }

    @Test
    fun sixDaysTheWeekAfterRepairTheShortWeek() {
        val completions = activeDays(week(1), 5) + activeDays(week(2), 3) + activeDays(week(3), 6)

        val streak = streakOn(week(3).plusDays(5), completions)

        assertEquals(3, streak.currentWeeks)
        assertEquals(StreakWeek(week(2), 3, REPAIRED), streak.finishedWeeks.last())
    }

    @Test
    fun repairedWeekStaysRepairedAfterTheRepairWeekEnds() {
        val completions = activeDays(week(1), 5) + activeDays(week(2), 3) + activeDays(week(3), 6)

        val streak = streakOn(week(4), completions)

        val expected = listOf(
            StreakWeek(week(1), 5, COUNTED),
            StreakWeek(week(2), 3, REPAIRED),
            StreakWeek(week(3), 6, COUNTED),
        )
        assertEquals(expected, streak.finishedWeeks)
        assertEquals(3, streak.currentWeeks)
        assertEquals(5, streak.thisWeekTarget)
    }

    @Test
    fun fiveDayWeekAfterAnUnrepairedShortWeekStartsANewSeries() {
        val completions = activeDays(week(1), 5) + activeDays(week(2), 5) + activeDays(week(3), 2) +
            activeDays(week(4), 5)

        val streak = streakOn(week(5), completions)

        assertEquals(1, streak.currentWeeks)
        assertEquals(2, streak.bestWeeks)
        assertFalse(streak.isFreshStart)
        assertEquals(listOf(COUNTED, COUNTED, SHORT, COUNTED), streak.finishedWeeks.map { it.status })
    }

    @Test
    fun unrepairedShortWeekGivesAFreshStartAndKeepsTheBest() {
        val completions = activeDays(week(1), 5) + activeDays(week(2), 5) + activeDays(week(3), 2) +
            activeDays(week(4), 1)

        val streak = streakOn(week(5), completions)

        assertEquals(0, streak.currentWeeks)
        assertEquals(2, streak.bestWeeks)
        assertTrue(streak.isFreshStart)
        assertEquals(5, streak.thisWeekTarget)
    }

    @Test
    fun repairWeekBecomesAFreshStartOnceSixDaysAreOutOfReach() {
        val completions = activeDays(week(1), 5) + activeDays(week(2), 3) + activeDays(week(3), 1)

        val wednesday = streakOn(week(3).plusDays(2), completions)
        val thursday = streakOn(week(3).plusDays(3), completions)

        assertEquals(6, wednesday.thisWeekTarget)
        assertEquals(1, wednesday.currentWeeks)
        assertEquals(5, thursday.thisWeekTarget)
        assertEquals(0, thursday.currentWeeks)
        assertEquals(1, thursday.bestWeeks)
        assertTrue(thursday.isFreshStart)
    }

    @Test
    fun firstWeekBelowFiveDaysIsNeverShort() {
        val completions = activeDays(week(1).plusDays(3), 4) + activeDays(week(2), 5)

        val streak = streakOn(week(3), completions)

        assertEquals(listOf(StreakWeek(week(2), 5, COUNTED)), streak.finishedWeeks)
        assertEquals(1, streak.currentWeeks)
        assertEquals(5, streak.thisWeekTarget)
    }

    @Test
    fun severalTasksOnOneDayCountAsOneActiveDay() {
        val monday = week(1)
        val completions = listOf(timeOn(monday, "09:00"), timeOn(monday, "13:00"), timeOn(monday, "21:00")) +
            activeDays(monday.plusDays(1), 2)

        val streak = streakOn(monday.plusDays(2), completions)

        assertEquals(3, streak.thisWeekActiveDays)
        assertEquals(3, streak.totalActiveDays)
    }

    @Test
    fun taskBeforeFourInTheMorningCountsForThePreviousDay() {
        val completions = activeDays(week(1).plusDays(1), 4) + timeOn(week(2), "03:59")

        val streak = streakOn(week(2), completions)

        assertEquals(listOf(StreakWeek(week(1), 5, COUNTED)), streak.finishedWeeks)
        assertEquals(0, streak.thisWeekActiveDays)
    }

    @Test
    fun completionsAfterNowAreIgnored() {
        val completions = activeDays(week(1), 5) + timeOn(week(2), "18:00")

        val streak = weeklyStreak(completions, timeOn(week(2), "09:00"), ZONE)

        assertEquals(0, streak.thisWeekActiveDays)
        assertEquals(5, streak.totalActiveDays)
    }

    @Test
    fun weekWithTheAutumnClockChangeCountsByUsageDay() {
        // Clocks go back on Sunday 25 October 2026; the task at 03:30 on Monday still belongs to that Sunday.
        val monday = LocalDate.of(2026, 10, 19)
        val completions = activeDays(monday.plusDays(1), 4) + timeOn(monday.plusDays(7), "03:30")

        val streak = streakOn(monday.plusDays(9), completions)

        assertEquals(listOf(StreakWeek(monday, 5, COUNTED)), streak.finishedWeeks)
    }

    // Monday 16 November 2026 starts week 1.
    private fun week(number: Int): LocalDate = LocalDate.of(2026, 11, 16).plusWeeks(number - 1L)

    private fun activeDays(from: LocalDate, count: Int): List<Instant> =
        (0 until count).map { timeOn(from.plusDays(it.toLong()), "10:00") }

    private fun timeOn(date: LocalDate, time: String): Instant =
        date.atTime(LocalTime.parse(time)).atZone(ZONE).toInstant()

    private fun streakOn(date: LocalDate, completions: List<Instant>) =
        weeklyStreak(completions, timeOn(date, "20:00"), ZONE)
}
