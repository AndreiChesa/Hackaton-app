package com.example.wellness_phone.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset

class WindDownTimesTest {

    @Test
    fun windDownIsOneHourBeforeBedtime() {
        assertEquals(LocalTime.of(22, 30), windDownFor(LocalTime.of(23, 30)))
    }

    @Test
    fun windDownCrossesMidnightBackwards() {
        assertEquals(LocalTime.of(23, 30), windDownFor(LocalTime.of(0, 30)))
    }

    @Test
    fun bedtimeChoicesCoverTheWholeDayFromFiveInOrder() {
        val choices = bedtimeChoices()

        assertEquals(LocalTime.of(5, 0), choices.first())
        assertEquals(LocalTime.of(4, 45), choices.last())
        assertTrue(LocalTime.of(12, 0) in choices)
        assertEquals(EXPECTED_BEDTIME_CHOICES, choices.size)
        choices.zipWithNext().forEach { (earlier, later) ->
            assertEquals(DetectionThresholds.BEDTIME_CHOICE_STEP.toMinutes(), minutesBetween(earlier, later))
        }
    }

    @Test
    fun defaultBedtimeIsAChoice() {
        assertTrue(DetectionThresholds.DEFAULT_BEDTIME in bedtimeChoices())
    }

    @Test
    fun everyBedtimeChoiceGivesAWindDownThatDetectionUses() {
        bedtimeChoices().forEach { bedtime ->
            assertTrue("bedtime $bedtime", isAfterWindDown(LAST_MINUTE_OF_USAGE_DAY, windDownFor(bedtime), ZoneOffset.UTC))
        }
    }

    @Test
    fun bedtimeListOpensTwoRowsAboveTheChosenOrSuggestedTime() {
        val choices = bedtimeChoices()

        assertEquals(LocalTime.of(11, 30), choices[bedtimeListStart(LocalTime.of(12, 0))])
        assertEquals(LocalTime.of(23, 0), choices[bedtimeListStart(null)])
        assertEquals(0, bedtimeListStart(LocalTime.of(5, 15)))
    }

    @Test
    fun budgetChoicesRunFromThirtyToTwoFortyInQuarterHours() {
        val choices = budgetChoices()

        assertEquals(30, choices.first())
        assertEquals(240, choices.last())
        assertEquals(EXPECTED_BUDGET_CHOICES, choices.size)
        assertTrue(choices.zipWithNext().all { (earlier, later) -> later - earlier == 15 })
        assertTrue(DetectionThresholds.DEFAULT_DAILY_BUDGET_MINUTES in choices)
    }

    private fun minutesBetween(earlier: LocalTime, later: LocalTime): Long {
        val difference = later.toSecondOfDay() - earlier.toSecondOfDay()
        val wrapped = if (difference < 0) difference + SECONDS_PER_DAY else difference
        return wrapped / SECONDS_PER_MINUTE.toLong()
    }

    private companion object {
        // 03:59 is the end of the usage day that began at 04:00 on 1 January.
        val LAST_MINUTE_OF_USAGE_DAY: Instant = Instant.parse("2026-01-02T03:59:00Z")
        const val EXPECTED_BEDTIME_CHOICES = 96
        const val EXPECTED_BUDGET_CHOICES = 15
        const val SECONDS_PER_DAY = 86_400
        const val SECONDS_PER_MINUTE = 60
    }
}
