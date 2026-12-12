package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.detection.usageDayStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Instant

private const val USAGE_DAY_CHECK_MS = 60_000L

// Emits the start of the current usage day, and again when it rolls over at 04:00, so "done today" clears
// without a restart. It polls the clock instead of sleeping until 04:00, because demo mode can move the clock.
fun usageDayStarts(clock: Clock, checkEveryMillis: Long = USAGE_DAY_CHECK_MS): Flow<Instant> = flow {
    while (true) {
        emit(usageDayStart(clock.instant(), clock.zone))
        delay(checkEveryMillis)
    }
}.distinctUntilChanged()
