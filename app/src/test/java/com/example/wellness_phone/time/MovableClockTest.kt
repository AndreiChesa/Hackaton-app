package com.example.wellness_phone.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class MovableClockTest {
    private val start = Instant.parse("2026-01-01T10:00:00Z")
    private val zone = ZoneId.of("Europe/Bucharest")
    private val clock = MovableClock(Clock.fixed(start, zone))

    @Test
    fun withoutOffsetReturnsBaseTime() {
        assertEquals(start, clock.instant())
    }

    @Test
    fun offsetMovesTimeForward() {
        clock.offset = Duration.ofHours(5)

        assertEquals(start.plus(Duration.ofHours(5)), clock.instant())
    }

    @Test
    fun offsetCanBeResetToZero() {
        clock.offset = Duration.ofHours(5)
        clock.offset = Duration.ZERO

        assertEquals(start, clock.instant())
    }

    @Test
    fun realInstantIgnoresTheOffset() {
        clock.offset = Duration.ofHours(5)

        assertEquals(start, clock.realInstant())
    }

    @Test
    fun keepsBaseZone() {
        assertEquals(zone, clock.zone)
    }

    @Test
    fun withZoneKeepsOffset() {
        clock.offset = Duration.ofHours(1)

        assertEquals(start.plus(Duration.ofHours(1)), clock.withZone(ZoneId.of("UTC")).instant())
    }

    @Test
    fun withZoneFollowsLaterOffsetChanges() {
        val utcClock = clock.withZone(ZoneId.of("UTC"))

        clock.offset = Duration.ofHours(2)

        assertEquals(start.plus(Duration.ofHours(2)), utcClock.instant())
    }

    @Test
    fun setToJumpsToAbsoluteTime() {
        val target = Instant.parse("2026-03-05T22:30:00Z")

        clock.setTo(target)

        assertEquals(target, clock.instant())
    }

    @Test
    fun resetReturnsToRealTime() {
        clock.setTo(Instant.parse("2026-03-05T22:30:00Z"))

        clock.reset()

        assertEquals(start, clock.instant())
    }

    @Test
    fun clocksSharingStateAreEqual() {
        assertEquals(clock.withZone(zone), clock)
        assertEquals(clock.withZone(zone).hashCode(), clock.hashCode())
    }

    @Test
    fun clocksWithSeparateStateAreNotEqual() {
        assertNotEquals(MovableClock(Clock.fixed(start, zone)), clock)
    }

    @Test
    fun zoneIsReadAgainAtEachUseAndTheOffsetIsKept() {
        var phoneZone = zone
        val followingClock = MovableClock(Clock.fixed(start, ZoneOffset.UTC)) { phoneZone }
        followingClock.offset = Duration.ofHours(1)

        phoneZone = ZoneId.of("Asia/Tokyo")

        assertEquals(ZoneId.of("Asia/Tokyo"), followingClock.zone)
        assertEquals(LocalDateTime.of(2026, 1, 1, 20, 0), LocalDateTime.now(followingClock))
    }
}
