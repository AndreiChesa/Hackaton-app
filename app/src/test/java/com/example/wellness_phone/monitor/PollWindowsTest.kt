package com.example.wellness_phone.monitor

import com.example.wellness_phone.detection.at
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class PollWindowsTest {

    @Test
    fun aShortGapIsOneWindow() {
        assertEquals(listOf(PollWindow(at("10:00"), at("10:00:01.5"))), pollWindows(at("10:00"), at("10:00:01.5")))
    }

    @Test
    fun nothingToReadWhenFromIsNotBeforeTo() {
        assertTrue(pollWindows(at("10:00"), at("10:00")).isEmpty())
        assertTrue(pollWindows(at("10:01"), at("10:00")).isEmpty())
    }

    @Test
    fun aWeekIsSplitIntoContiguousDays() {
        val windows = pollWindows(at("12:00", day = 7), at("15:00", day = 14))

        assertEquals(8, windows.size)
        assertEquals(at("12:00", day = 7), windows.first().from)
        assertEquals(at("15:00", day = 14), windows.last().to)
        windows.zipWithNext { previous, next -> assertEquals(previous.to, next.from) }
        assertTrue(windows.all { Duration.between(it.from, it.to) <= Duration.ofDays(1) })
    }
}
