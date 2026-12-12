package com.example.wellness_phone.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration

class TaggedSessionsTest {

    private val tagged = setOf(APP_A, APP_B)

    @Test
    fun fourteenMinutesFiftyNineSecondsIsNotRisky() {
        val intervals = listOf(interval(APP_A, "10:00", "10:14:59"))

        val session = buildTaggedSessions(intervals, tagged).single()

        assertNull(session.riskyAt(intervals))
    }

    @Test
    fun fifteenMinutesIsRisky() {
        val intervals = listOf(interval(APP_A, "10:00", "10:15"))

        val session = buildTaggedSessions(intervals, tagged).single()

        assertEquals(at("10:15"), session.riskyAt(intervals))
    }

    @Test
    fun countsOnlyTheTimeFromTheGivenStart() {
        val intervals = listOf(interval(APP_A, "10:00", "10:30"))

        val session = buildTaggedSessions(intervals, tagged).single()

        assertEquals(at("10:25"), session.riskyAt(intervals, from = at("10:10")))
    }

    @Test
    fun startInsideAGapCountsFromTheNextUse() {
        val intervals = listOf(
            interval(APP_A, "10:00", "10:10"),
            interval(UNTAGGED, "10:10", "10:10:30"),
            interval(APP_A, "10:10:30", "10:30"),
        )

        val session = buildTaggedSessions(intervals, tagged).single()

        assertEquals(at("10:25:30"), session.riskyAt(intervals, from = at("10:10:15")))
    }

    @Test
    fun timeAcrossTaggedAppsCombines() {
        val intervals = listOf(interval(APP_A, "10:00", "10:12"), interval(APP_B, "10:12", "10:20"))

        val session = buildTaggedSessions(intervals, tagged).single()

        assertEquals(Duration.ofMinutes(20), session.activeTime)
        assertEquals(setOf(APP_A, APP_B), session.packages)
        assertEquals(at("10:15"), session.riskyAt(intervals))
    }

    @Test
    fun gapUnderOneMinuteMergesButDoesNotCount() {
        val intervals = listOf(
            interval(APP_A, "10:00", "10:10"),
            interval(UNTAGGED, "10:10", "10:10:59"),
            interval(APP_A, "10:10:59", "10:20:59"),
        )

        val session = buildTaggedSessions(intervals, tagged).single()

        assertEquals(Duration.ofMinutes(20), session.activeTime)
        assertEquals(at("10:15:59"), session.riskyAt(intervals))
    }

    @Test
    fun gapOfOneMinuteSplitsSession() {
        val intervals = listOf(interval(APP_A, "10:00", "10:10"), interval(APP_A, "10:11", "10:21"))

        val sessions = buildTaggedSessions(intervals, tagged)

        assertEquals(2, sessions.size)
        assertNull(sessions.last().riskyAt(intervals))
    }

    @Test
    fun untaggedAppsAreIgnored() {
        val intervals = listOf(interval(UNTAGGED, "10:00", "11:00"))

        assertEquals(emptyList<TaggedSession>(), buildTaggedSessions(intervals, tagged))
    }

    @Test
    fun sessionCrossingMidnightStaysOne() {
        val intervals = listOf(interval(APP_A, "23:50", "00:15", day = 14, toDay = 15))

        val session = buildTaggedSessions(intervals, tagged).single()

        assertEquals(at("00:05", day = 15), session.riskyAt(intervals))
    }
}
