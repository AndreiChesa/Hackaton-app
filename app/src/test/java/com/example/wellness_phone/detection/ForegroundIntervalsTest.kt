package com.example.wellness_phone.detection

import com.example.wellness_phone.detection.UsageEventType.APP_BACKGROUND
import com.example.wellness_phone.detection.UsageEventType.APP_FOREGROUND
import com.example.wellness_phone.detection.UsageEventType.KEYGUARD_SHOWN
import com.example.wellness_phone.detection.UsageEventType.SCREEN_OFF
import org.junit.Assert.assertEquals
import org.junit.Test

class ForegroundIntervalsTest {

    @Test
    fun foregroundThenBackgroundGivesOneInterval() {
        val events = listOf(event(APP_FOREGROUND, "10:00", APP_A), event(APP_BACKGROUND, "10:05", APP_A))

        assertEquals(listOf(interval(APP_A, "10:00", "10:05")), buildForegroundIntervals(events, at("11:00")))
    }

    @Test
    fun latePauseOfPreviousAppDoesNotCloseNextApp() {
        val events = listOf(
            event(APP_FOREGROUND, "10:00", APP_A),
            event(APP_FOREGROUND, "10:05", APP_B),
            event(APP_BACKGROUND, "10:05:01", APP_A),
            event(APP_BACKGROUND, "10:10", APP_B),
        )

        val expected = listOf(interval(APP_A, "10:00", "10:05"), interval(APP_B, "10:05", "10:10"))
        assertEquals(expected, buildForegroundIntervals(events, at("11:00")))
    }

    @Test
    fun screenOffClosesInterval() {
        val events = listOf(event(APP_FOREGROUND, "10:00", APP_A), event(SCREEN_OFF, "10:03"))

        assertEquals(listOf(interval(APP_A, "10:00", "10:03")), buildForegroundIntervals(events, at("11:00")))
    }

    @Test
    fun keyguardShownClosesInterval() {
        val events = listOf(event(APP_FOREGROUND, "10:00", APP_A), event(KEYGUARD_SHOWN, "10:04"))

        assertEquals(listOf(interval(APP_A, "10:00", "10:04")), buildForegroundIntervals(events, at("11:00")))
    }

    @Test
    fun openIntervalEndsAtNow() {
        val events = listOf(event(APP_FOREGROUND, "10:00", APP_A))

        assertEquals(listOf(interval(APP_A, "10:00", "10:07")), buildForegroundIntervals(events, at("10:07")))
    }

    @Test
    fun unsortedEventsAreOrderedByTime() {
        val events = listOf(
            event(APP_BACKGROUND, "10:10", APP_B),
            event(APP_FOREGROUND, "10:05", APP_B),
            event(APP_FOREGROUND, "10:00", APP_A),
        )

        val expected = listOf(interval(APP_A, "10:00", "10:05"), interval(APP_B, "10:05", "10:10"))
        assertEquals(expected, buildForegroundIntervals(events, at("11:00")))
    }

    @Test
    fun sameAppActivityHopKeepsIntervalOpen() {
        val events = listOf(
            event(APP_FOREGROUND, "10:00", APP_A),
            event(APP_FOREGROUND, "10:10", APP_A),
            event(APP_BACKGROUND, "10:10:01", APP_A),
        )

        assertEquals(listOf(interval(APP_A, "10:00", "10:30")), buildForegroundIntervals(events, at("10:30")))
    }

    @Test
    fun nestedActivitiesCloseOnLastPause() {
        val events = listOf(
            event(APP_FOREGROUND, "10:00", APP_A),
            event(APP_FOREGROUND, "10:02", APP_A),
            event(APP_FOREGROUND, "10:04", APP_A),
            event(APP_BACKGROUND, "10:04:01", APP_A),
            event(APP_BACKGROUND, "10:04:02", APP_A),
            event(APP_BACKGROUND, "10:06", APP_A),
        )

        assertEquals(listOf(interval(APP_A, "10:00", "10:06")), buildForegroundIntervals(events, at("11:00")))
    }

    @Test
    fun extraPauseAfterCloseIsIgnored() {
        val events = listOf(
            event(APP_FOREGROUND, "10:00", APP_A),
            event(APP_BACKGROUND, "10:05", APP_A),
            event(APP_BACKGROUND, "10:06", APP_A),
            event(APP_FOREGROUND, "10:10", APP_A),
            event(APP_BACKGROUND, "10:15", APP_A),
        )

        val expected = listOf(interval(APP_A, "10:00", "10:05"), interval(APP_A, "10:10", "10:15"))
        assertEquals(expected, buildForegroundIntervals(events, at("11:00")))
    }

    @Test
    fun unpairedResumeStaysOpenUntilScreenOff() {
        val events = listOf(
            event(APP_FOREGROUND, "10:00", APP_A),
            event(APP_FOREGROUND, "10:02", APP_A),
            event(APP_BACKGROUND, "10:06", APP_A),
            event(SCREEN_OFF, "10:20"),
        )

        assertEquals(listOf(interval(APP_A, "10:00", "10:20")), buildForegroundIntervals(events, at("11:00")))
    }

    @Test
    fun zeroLengthIntervalsAreDropped() {
        val events = listOf(event(APP_FOREGROUND, "10:00", APP_A), event(SCREEN_OFF, "10:00"))

        assertEquals(emptyList<ForegroundInterval>(), buildForegroundIntervals(events, at("11:00")))
    }
}
