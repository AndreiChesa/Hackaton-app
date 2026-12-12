package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class UsageDayTickerTest {

    @Test
    fun emitsTheUsageDayAndAgainOnlyWhenItRollsOver() = runTest {
        val clock = MovableClock(SchedulerClock(testScheduler))
        clock.offset = Duration.ofHours(3) // 03:00, still the evening before
        val emitted = mutableListOf<Instant>()
        val job = launch { usageDayStarts(clock, checkEveryMillis = 60_000).take(2).toList(emitted) }
        runCurrent()
        val firstDay = usageDayStart(clock.instant(), clock.zone)

        advanceTimeBy(30 * 60_000L) // 03:30: same usage day
        runCurrent()
        assertEquals(listOf(firstDay), emitted)

        advanceTimeBy(31 * 60_000L) // past 04:00
        runCurrent()
        assertEquals(listOf(firstDay, firstDay.plus(Duration.ofDays(1))), emitted)
        job.cancel()
    }
}
