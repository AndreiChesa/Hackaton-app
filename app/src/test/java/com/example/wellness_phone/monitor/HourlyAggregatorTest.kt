package com.example.wellness_phone.monitor

import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.APP_B
import com.example.wellness_phone.detection.ForegroundInterval
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.interval
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class HourlyAggregatorTest {

    private val dec14 = LocalDate.of(2026, 12, 14)

    @Test
    fun intervalInsideOneHourGivesOneBucket() {
        val result = splitIntoHourlyMinutes(listOf(interval(APP_A, "21:10", "21:40")), ZONE)

        assertEquals(listOf(HourlyMinutes(dec14, 21, APP_A, 30.0)), result)
    }

    @Test
    fun intervalCrossingAnHourIsSplit() {
        val result = splitIntoHourlyMinutes(listOf(interval(APP_A, "21:50", "22:05")), ZONE)

        assertEquals(listOf(HourlyMinutes(dec14, 21, APP_A, 10.0), HourlyMinutes(dec14, 22, APP_A, 5.0)), result)
    }

    @Test
    fun intervalCrossingMidnightMovesToTheNextDate() {
        val result = splitIntoHourlyMinutes(listOf(interval(APP_A, "23:45", "00:30", day = 14, toDay = 15)), ZONE)

        val expected = listOf(HourlyMinutes(dec14, 23, APP_A, 15.0), HourlyMinutes(dec14.plusDays(1), 0, APP_A, 30.0))
        assertEquals(expected, result)
    }

    @Test
    fun packagesAreKeptApartAndSameHourIsSummed() {
        val intervals = listOf(
            interval(APP_A, "10:00", "10:05"),
            interval(APP_B, "10:05", "10:20"),
            interval(APP_A, "10:20", "10:30"),
        )

        val result = splitIntoHourlyMinutes(intervals, ZONE)

        assertEquals(listOf(HourlyMinutes(dec14, 10, APP_A, 15.0), HourlyMinutes(dec14, 10, APP_B, 15.0)), result)
    }

    @Test
    fun keepsFractionsOfAMinute() {
        val result = splitIntoHourlyMinutes(listOf(interval(APP_A, "10:00:00", "10:00:30")), ZONE)

        assertEquals(0.5, result.single().minutes, 1e-9)
    }

    @Test
    fun springForwardSkipsTheMissingHour() {
        // 2026-03-29 in Bucharest: 03:00 EET jumps to 04:00 EEST, so 02:30 to 04:30 local is one real hour.
        val start = LocalDateTime.of(2026, 3, 29, 2, 30).atOffset(ZoneOffset.ofHours(2)).toInstant()
        val end = LocalDateTime.of(2026, 3, 29, 4, 30).atOffset(ZoneOffset.ofHours(3)).toInstant()

        val result = splitIntoHourlyMinutes(listOf(ForegroundInterval(APP_A, start, end)), ZONE)

        val march29 = LocalDate.of(2026, 3, 29)
        assertEquals(listOf(HourlyMinutes(march29, 2, APP_A, 30.0), HourlyMinutes(march29, 4, APP_A, 30.0)), result)
    }

    @Test
    fun fallBackPutsTheRepeatedHourInOneBucket() {
        // 2026-10-25 in Bucharest: 04:00 EEST falls back to 03:00 EET, so 03:30 EEST to 03:30 EET is one real hour.
        val start = LocalDateTime.of(2026, 10, 25, 3, 30).atOffset(ZoneOffset.ofHours(3)).toInstant()
        val end = LocalDateTime.of(2026, 10, 25, 3, 30).atOffset(ZoneOffset.ofHours(2)).toInstant()

        val result = splitIntoHourlyMinutes(listOf(ForegroundInterval(APP_A, start, end)), ZONE)

        assertEquals(listOf(HourlyMinutes(LocalDate.of(2026, 10, 25), 3, APP_A, 60.0)), result)
    }
}
