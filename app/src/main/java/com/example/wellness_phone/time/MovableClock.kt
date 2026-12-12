package com.example.wellness_phone.time

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicReference

class MovableClock private constructor(
    private val base: Clock,
    private val sharedOffset: AtomicReference<Duration>,
) : Clock() {
    constructor(base: Clock) : this(base, AtomicReference(Duration.ZERO))

    var offset: Duration
        get() = sharedOffset.get()
        set(value) = sharedOffset.set(value)

    fun setTo(target: Instant) {
        offset = Duration.between(base.instant(), target)
    }

    fun reset() {
        offset = Duration.ZERO
    }

    override fun getZone(): ZoneId = base.zone

    override fun withZone(zone: ZoneId): Clock = MovableClock(base.withZone(zone), sharedOffset)

    override fun instant(): Instant = base.instant().plus(offset)

    override fun equals(other: Any?): Boolean =
        other is MovableClock && base == other.base && sharedOffset === other.sharedOffset

    override fun hashCode(): Int = 31 * base.hashCode() + System.identityHashCode(sharedOffset)
}
