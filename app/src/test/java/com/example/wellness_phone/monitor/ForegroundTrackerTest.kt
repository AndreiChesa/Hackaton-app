package com.example.wellness_phone.monitor

import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.APP_B
import com.example.wellness_phone.detection.UsageEventType.APP_BACKGROUND
import com.example.wellness_phone.detection.UsageEventType.APP_FOREGROUND
import com.example.wellness_phone.detection.UsageEventType.SCREEN_OFF
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.detection.event
import com.example.wellness_phone.detection.interval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundTrackerTest {

    private val tracker = ForegroundTracker()

    @Test
    fun countsTheOpenAppUpToNowAndRemembersIt() {
        val counted = tracker.advance(listOf(event(APP_FOREGROUND, "10:00", APP_A)), at("10:01"))

        assertEquals(listOf(interval(APP_A, "10:00", "10:01")), counted)
        assertEquals(APP_A, tracker.openPackage)
    }

    @Test
    fun nextPollCountsOnlyTheNewTime() {
        tracker.advance(listOf(event(APP_FOREGROUND, "10:00", APP_A)), at("10:01"))

        val counted = tracker.advance(emptyList(), at("10:03"))

        assertEquals(listOf(interval(APP_A, "10:01", "10:03")), counted)
    }

    @Test
    fun switchingAppsClosesThePreviousOne() {
        tracker.advance(listOf(event(APP_FOREGROUND, "10:00", APP_A)), at("10:01"))

        val counted = tracker.advance(
            listOf(event(APP_FOREGROUND, "10:02", APP_B), event(APP_BACKGROUND, "10:02:01", APP_A)),
            at("10:04"),
        )

        assertEquals(listOf(interval(APP_A, "10:01", "10:02"), interval(APP_B, "10:02", "10:04")), counted)
        assertEquals(APP_B, tracker.openPackage)
    }

    @Test
    fun lateEventsAreNotCountedTwice() {
        tracker.advance(listOf(event(APP_FOREGROUND, "10:00", APP_A)), at("10:05"))

        val counted = tracker.advance(
            listOf(event(APP_FOREGROUND, "10:04:59", APP_B), event(APP_BACKGROUND, "10:04:59", APP_A)),
            at("10:06"),
        )

        assertEquals(listOf(interval(APP_B, "10:05", "10:06")), counted)
        assertEquals(APP_B, tracker.openPackage)
    }

    @Test
    fun screenOffEventLeavesNothingOpen() {
        tracker.advance(listOf(event(APP_FOREGROUND, "10:00", APP_A), event(SCREEN_OFF, "10:02")), at("10:03"))

        assertNull(tracker.openPackage)
        assertEquals(emptyList<Any>(), tracker.advance(emptyList(), at("11:00")))
    }

    @Test
    fun closeAtStopsCountingWhileTheScreenIsOff() {
        tracker.advance(listOf(event(APP_FOREGROUND, "10:00", APP_A)), at("10:01"))

        val closing = tracker.closeAt(at("10:02"))
        val afterScreenOff = tracker.advance(emptyList(), at("11:00"))

        assertEquals(listOf(interval(APP_A, "10:01", "10:02")), closing)
        assertEquals(emptyList<Any>(), afterScreenOff)
        assertNull(tracker.openPackage)
    }

    @Test
    fun clockGoingBackwardsCountsNothing() {
        tracker.advance(listOf(event(APP_FOREGROUND, "10:00", APP_A)), at("10:05"))

        assertEquals(emptyList<Any>(), tracker.advance(emptyList(), at("10:04")))
    }
}
