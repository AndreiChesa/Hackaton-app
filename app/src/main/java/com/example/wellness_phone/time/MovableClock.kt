package com.example.wellness_phone.time

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

// One shared instance, so demo mode can move time without anyone re-fetching the clock.
class MovableClock(private val base: Clock) : Clock() {
    @Volatile
    var offset: Duration = Duration.ZERO

    override fun getZone(): ZoneId = base.zone

    override fun withZone(zone: ZoneId): Clock = MovableClock(base.withZone(zone)).also { it.offset = offset }

    override fun instant(): Instant = base.instant().plus(offset)
}
