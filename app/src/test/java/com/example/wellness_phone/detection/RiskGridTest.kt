package com.example.wellness_phone.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class RiskGridTest {

    private val today = LocalDate.of(2026, 12, 21)
    private val fourWeeksAgo = LocalDate.of(2026, 11, 23)

    private fun bucket(day: Int, hour: Int, minutes: Double, month: Int = 12) =
        HourBucket(LocalDate.of(2026, month, day), hour, minutes)

    private fun split(from: String, to: String, day: Int = 14, toDay: Int = day) =
        splitIntoHourBuckets(listOf(interval(APP_A, from, to, day, toDay)), ZONE)

    private fun minutesByHour(buckets: List<HourBucket>) = buckets.associate { it.hour to it.minutes }

    @Test
    fun splitCutsIntervalAtHourBoundaries() {
        assertEquals(mapOf(17 to 10.0, 18 to 60.0, 19 to 10.0), minutesByHour(split("17:50", "19:10")))
    }

    @Test
    fun splitSumsAppsInTheSameHour() {
        val buckets = splitIntoHourBuckets(
            listOf(interval(APP_A, "20:00", "20:10"), interval(APP_B, "20:30", "20:45")),
            ZONE,
        )

        assertEquals(listOf(HourBucket(LocalDate.of(2026, 12, 14), 20, 25.0)), buckets)
    }

    @Test
    fun splitAcrossMidnightMovesToNextDate() {
        val buckets = split("23:50", "00:10", toDay = 15)

        assertEquals(
            setOf(HourBucket(LocalDate.of(2026, 12, 14), 23, 10.0), HourBucket(LocalDate.of(2026, 12, 15), 0, 10.0)),
            buckets.toSet(),
        )
    }

    @Test
    fun midnightCrossingChangesWeekdayInGrid() {
        val buckets = split("23:50", "00:10", toDay = 15)

        val grid = buildRiskGrid(buckets, observedFrom = LocalDate.of(2026, 12, 14), today = today)

        assertEquals(10.0, grid.minutesAt(DayOfWeek.MONDAY, 23), 1e-9)
        assertEquals(10.0, grid.minutesAt(DayOfWeek.TUESDAY, 0), 1e-9)
        assertEquals(0.0, grid.minutesAt(DayOfWeek.TUESDAY, 23), 1e-9)
    }

    @Test
    fun decayHalvesEachWeekBack() {
        val buckets = listOf(bucket(14, 20, 60.0), bucket(7, 20, 30.0), bucket(30, 20, 0.0, month = 11))

        val grid = buildRiskGrid(buckets, fourWeeksAgo, today)

        // Mondays Dec 14, Dec 7, Nov 30, Nov 23 weigh 1, 0.5, 0.25, 0.125.
        assertEquals((60.0 + 0.5 * 30.0) / 1.875, grid.minutesAt(DayOfWeek.MONDAY, 20), 1e-9)
    }

    @Test
    fun missingBucketOnObservedDateCountsAsZero() {
        val grid = buildRiskGrid(listOf(bucket(14, 20, 60.0)), LocalDate.of(2026, 12, 7), today)

        assertEquals(60.0 / 1.5, grid.minutesAt(DayOfWeek.MONDAY, 20), 1e-9)
    }

    @Test
    fun bucketsOfTheSameDateAndHourAddUp() {
        val buckets = listOf(bucket(14, 20, 10.0), bucket(14, 20, 15.0))

        val grid = buildRiskGrid(buckets, LocalDate.of(2026, 12, 14), today)

        assertEquals(25.0, grid.minutesAt(DayOfWeek.MONDAY, 20), 1e-9)
    }

    @Test
    fun todayIsExcluded() {
        val grid = buildRiskGrid(listOf(bucket(21, 20, 50.0)), fourWeeksAgo, today)

        assertEquals(0.0, grid.minutesAt(DayOfWeek.MONDAY, 20), 1e-9)
    }

    @Test
    fun observedFromLimitsTheDenominator() {
        val grid = buildRiskGrid(listOf(bucket(14, 20, 60.0)), LocalDate.of(2026, 12, 14), today)

        assertEquals(60.0, grid.minutesAt(DayOfWeek.MONDAY, 20), 1e-9)
    }

    @Test
    fun daysOlderThanFourWeeksAreIgnored() {
        val grid = buildRiskGrid(listOf(bucket(16, 20, 60.0, month = 11)), LocalDate.of(2026, 1, 1), today)

        assertEquals(0.0, grid.minutesAt(DayOfWeek.MONDAY, 20), 1e-9)
    }

    @Test
    fun weekdayWithNoObservedDateIsZero() {
        val grid = buildRiskGrid(listOf(bucket(20, 20, 60.0)), LocalDate.of(2026, 12, 20), today)

        assertEquals(60.0, grid.minutesAt(DayOfWeek.SUNDAY, 20), 1e-9)
        assertEquals(0.0, grid.minutesAt(DayOfWeek.MONDAY, 20), 1e-9)
    }

    @Test
    fun fallBackRepeatedHourLandsInOneBucket() {
        // 02:30 EEST to 03:30 EET on 25 Oct 2026 is 120 real minutes; the 03:00 hour happens twice.
        val interval = ForegroundInterval(
            APP_A,
            LocalDateTime.of(2026, 10, 25, 2, 30).atZone(ZONE).toInstant(),
            LocalDateTime.of(2026, 10, 25, 3, 30).atZone(ZONE).withLaterOffsetAtOverlap().toInstant(),
        )

        val buckets = splitIntoHourBuckets(listOf(interval), ZONE)

        assertEquals(mapOf(2 to 30.0, 3 to 90.0), minutesByHour(buckets))
    }

    @Test
    fun springForwardMissingHourIsAnObservedZero() {
        // 02:30 EET to 05:30 EEST on 29 Mar 2026 skips 03:00 entirely.
        val interval = ForegroundInterval(
            APP_A,
            LocalDateTime.of(2026, 3, 29, 2, 30).atZone(ZONE).toInstant(),
            LocalDateTime.of(2026, 3, 29, 5, 30).atZone(ZONE).toInstant(),
        )

        val buckets = splitIntoHourBuckets(listOf(interval), ZONE)
        val grid = buildRiskGrid(buckets, LocalDate.of(2026, 3, 29), LocalDate.of(2026, 4, 5))

        assertEquals(mapOf(2 to 30.0, 4 to 60.0, 5 to 30.0), minutesByHour(buckets))
        assertEquals(0.0, grid.minutesAt(DayOfWeek.SUNDAY, 3), 1e-9)
        assertEquals(60.0, grid.minutesAt(DayOfWeek.SUNDAY, 4), 1e-9)
    }

    @Test
    fun aGridWithoutHistoryHasNoMinutes() {
        assertFalse(buildRiskGrid(emptyList(), today, today).hasMinutes)
        assertTrue(buildRiskGrid(listOf(bucket(14, 21, 3.0)), fourWeeksAgo, today).hasMinutes)
    }
}
