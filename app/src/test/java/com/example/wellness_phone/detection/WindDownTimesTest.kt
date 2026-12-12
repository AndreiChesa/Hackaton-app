package com.example.wellness_phone.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class WindDownTimesTest {

    @Test
    fun windDownRuleBoundaries() {
        assertFalse(isAllowedWindDownTime(LocalTime.of(11, 59)))
        assertTrue(isAllowedWindDownTime(LocalTime.of(12, 0)))
        assertTrue(isAllowedWindDownTime(LocalTime.of(23, 59)))
        assertTrue(isAllowedWindDownTime(LocalTime.of(0, 0)))
        assertTrue(isAllowedWindDownTime(LocalTime.of(3, 59)))
        assertFalse(isAllowedWindDownTime(LocalTime.of(4, 0)))
    }

    @Test
    fun bedtimeBoundaries() {
        assertFalse(isAllowedBedtime(LocalTime.of(19, 59)))
        assertTrue(isAllowedBedtime(LocalTime.of(20, 0)))
        assertTrue(isAllowedBedtime(LocalTime.of(0, 0)))
        assertTrue(isAllowedBedtime(LocalTime.of(3, 59)))
        assertFalse(isAllowedBedtime(LocalTime.of(4, 0)))
        assertFalse(isAllowedBedtime(LocalTime.of(12, 0)))
    }

    @Test
    fun windDownIsOneHourBeforeBedtime() {
        assertEquals(LocalTime.of(22, 30), windDownFor(LocalTime.of(23, 30)))
    }

    @Test
    fun windDownCrossesMidnightBackwards() {
        assertEquals(LocalTime.of(23, 30), windDownFor(LocalTime.of(0, 30)))
    }

    @Test
    fun bedtimeChoicesRunFromEightPmToQuarterToFourInOrder() {
        val choices = bedtimeChoices()

        assertEquals(LocalTime.of(20, 0), choices.first())
        assertEquals(LocalTime.of(3, 45), choices.last())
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
            assertTrue("bedtime $bedtime", isAllowedWindDownTime(windDownFor(bedtime)))
        }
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
        const val EXPECTED_BEDTIME_CHOICES = 32
        const val EXPECTED_BUDGET_CHOICES = 15
        const val SECONDS_PER_DAY = 86_400
        const val SECONDS_PER_MINUTE = 60
    }
}
