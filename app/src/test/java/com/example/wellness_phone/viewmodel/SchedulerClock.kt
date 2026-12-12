package com.example.wellness_phone.viewmodel

import kotlinx.coroutines.test.TestCoroutineScheduler
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** App clock tied to the test's virtual time: `advanceTimeBy` also moves the time the ViewModel reads. */
class SchedulerClock(private val scheduler: TestCoroutineScheduler) : Clock() {
    override fun millis(): Long = scheduler.currentTime

    override fun instant(): Instant = Instant.ofEpochMilli(millis())

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
