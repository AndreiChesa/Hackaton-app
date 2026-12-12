package com.example.wellness_phone.time

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicReference

class MovableClock private constructor(
    private val base: Clock,
    private val currentZone: () -> ZoneId,
    private val sharedOffset: AtomicReference<Duration>,
) : Clock() {
    constructor(base: Clock) : this(base, { base.zone }, AtomicReference(Duration.ZERO))

    // The zone is asked for at every read, so a time-zone change on the phone applies without a restart.
    constructor(base: Clock, currentZone: () -> ZoneId) : this(base, currentZone, AtomicReference(Duration.ZERO))

    var offset: Duration
        get() = sharedOffset.get()
        set(value) = sharedOffset.set(value)

    fun setTo(target: Instant) {
        offset = Duration.between(base.instant(), target)
    }

    fun reset() {
        offset = Duration.ZERO
    }

    override fun getZone(): ZoneId = currentZone()

    override fun withZone(zone: ZoneId): Clock = MovableClock(base, { zone }, sharedOffset)

    override fun instant(): Instant = base.instant().plus(offset)

    // For system usage events, whose timestamps stay on real time while demo mode moves this clock.
    fun realInstant(): Instant = base.instant()

    override fun equals(other: Any?): Boolean =
        other is MovableClock && base == other.base && zone == other.zone && sharedOffset === other.sharedOffset

    override fun hashCode(): Int = 31 * base.hashCode() + System.identityHashCode(sharedOffset)
}
