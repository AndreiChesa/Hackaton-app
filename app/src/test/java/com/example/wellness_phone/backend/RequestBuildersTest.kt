package com.example.wellness_phone.backend

import com.example.wellness_phone.data.HourlyUsageEntity
import com.example.wellness_phone.data.InterestEntity
import com.example.wellness_phone.data.WeeklyCheckInEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class RequestBuildersTest {

    private val zone = ZoneId.of("Europe/Bucharest")
    private val monday = LocalDate.parse("2026-12-07")
    private val saturday = LocalDate.parse("2026-12-12")
    private val tagged = setOf("com.social.app")

    private fun row(date: String, hour: Int, minutes: Double, packageName: String = "com.social.app") =
        HourlyUsageEntity(date, hour, packageName, minutes)

    @Test
    fun weekStartsOnMondayAt0400() {
        assertEquals(monday, weekStartOf(Instant.parse("2026-12-12T18:00:00Z"), zone))
        // Monday 02:00 local still belongs to the previous Sunday's usage day.
        assertEquals(LocalDate.parse("2026-11-30"), weekStartOf(Instant.parse("2026-12-07T00:00:00Z"), zone))
        assertEquals(monday, weekStartOf(Instant.parse("2026-12-07T02:00:00Z"), zone))
    }

    @Test
    fun gridHoursBefore0400CountTowardThePreviousDay() {
        val rows = listOf(
            row("2026-12-07", 3, 7.0),
            row("2026-12-08", 2, 5.0),
            row("2026-12-14", 1, 6.0),
        )

        val grid = taggedMinutesByHour(rows, tagged, monday, 0..6)

        assertEquals(5, grid[0][2])
        assertEquals(6, grid[6][1])
        assertEquals(11, grid.sumOf { it.sum() })
    }

    @Test
    fun gridSumsTaggedAppsOnlyAndCapsEachCellAt60() {
        val rows = listOf(
            row("2026-12-09", 21, 40.0),
            row("2026-12-09", 21, 35.0, "com.other.social"),
            row("2026-12-09", 21, 50.0, "com.untagged.app"),
            row("2026-12-09", 22, 12.4),
        )

        val grid = taggedMinutesByHour(rows, tagged + "com.other.social", monday, 0..5)

        assertEquals(60, grid[2][21])
        assertEquals(12, grid[2][22])
    }

    @Test
    fun gridIsSevenByTwentyFourWithZerosForEmptyAndUncountedDays() {
        val rows = listOf(row("2026-12-07", 10, 15.0), row("2026-12-10", 10, 15.0))

        val grid = taggedMinutesByHour(rows, tagged, monday, 2..5)

        assertEquals(7, grid.size)
        assertTrue(grid.all { it.size == 24 })
        assertEquals(0, grid[0][10])
        assertEquals(15, grid[3][10])
        assertEquals(15, grid.sumOf { it.sum() })
    }

    @Test
    fun countedDaysRunFromTheFirstMonitoredDayThroughToday() {
        val rows = listOf(row("2026-12-01", 10, 5.0), row("2026-12-09", 10, 0.5, "com.untagged.app"))

        assertEquals(2..5, countedDays(rows, monday, saturday))
        assertEquals(5..5, countedDays(emptyList(), monday, saturday))
        assertEquals(7, countedDays(listOf(row("2026-12-07", 4, 1.0)), monday, LocalDate.parse("2026-12-13")).count())
    }

    @Test
    fun baselineIsTheAverageTaggedMinutesOfLastWeeksMonitoredDays() {
        val rows = listOf(
            row("2026-11-30", 20, 90.0),
            row("2026-12-01", 20, 30.0),
            row("2026-12-02", 20, 9.0, "com.untagged.app"),
            row("2026-12-07", 2, 30.0),
            row("2026-12-08", 20, 500.0),
        )

        // 150 tagged minutes over 4 monitored days (Monday 02:00 belongs to Sunday); the untagged day counts too.
        assertEquals(38, baselineMinutesPerDay(rows, tagged, monday))
        assertEquals(0, baselineMinutesPerDay(listOf(row("2026-12-08", 20, 30.0)), tagged, monday))
    }

    @Test
    fun suggestionsRequestKeepsEnabledInterestsWithinLimits() {
        val interests = listOf(
            InterestEntity(1, " reading ", enabled = true),
            InterestEntity(2, "guitar", enabled = false),
            InterestEntity(3, "x".repeat(50), enabled = true),
            InterestEntity(4, "  ", enabled = true),
        ) + List(12) { InterestEntity(10L + it, "interest $it") }

        val request = suggestionsRequest(interests, availableMinutes = 200)!!

        assertEquals("reading", request.interests[0])
        assertEquals(40, request.interests[1].length)
        assertEquals(10, request.interests.size)
        assertEquals(120, request.availableMinutes)
        assertEquals(5, suggestionsRequest(interests, availableMinutes = 1)!!.availableMinutes)
    }

    @Test
    fun noEnabledInterestMeansNoSuggestionsRequest() {
        assertNull(suggestionsRequest(listOf(InterestEntity(1, "gym", enabled = false)), 20))
    }

    @Test
    fun checkInColumnsMapToTheContractKeys() {
        val entity = WeeklyCheckInEntity("2026-12-07", 1, 2, 3, 4, 5, ifThenPlan = null, answeredAtMillis = 0)

        assertEquals(CheckIn(feltControl = 1, focus = 2, nightsSleepDelayed = 3, weekMood = 4, offlineSatisfaction = 5), checkInFrom(entity))
    }

    @Test
    fun optionalFieldsAreTrimmedToTheContractLimits() {
        assertNull(budgetForReview(enabled = false, dailyBudgetMinutes = 90))
        assertNull(budgetForReview(enabled = true, dailyBudgetMinutes = null))
        assertEquals(90, budgetForReview(enabled = true, dailyBudgetMinutes = 90))
        assertNull(lastPlanForReview("  "))
        assertEquals(160, lastPlanForReview("x".repeat(200))!!.length)
        val titles = taskTitlesForReview(listOf("", "x".repeat(70)) + List(6) { "task $it" })
        assertEquals(5, titles.size)
        assertEquals(60, titles[0].length)
    }
}
