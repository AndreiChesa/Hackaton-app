package com.example.wellness_phone.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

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
    fun keepsBaseZone() {
        assertEquals(zone, clock.zone)
    }

    @Test
    fun withZoneKeepsOffset() {
        clock.offset = Duration.ofHours(1)

        assertEquals(start.plus(Duration.ofHours(1)), clock.withZone(ZoneId.of("UTC")).instant())
    }
}
