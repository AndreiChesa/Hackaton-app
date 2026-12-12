package com.example.wellness_phone.data

import java.time.Clock
import java.time.Duration
import java.time.LocalDate

// How long rows are kept (issue #4). usage_events retention is handled by the monitor.
val NUDGE_LOG_RETENTION: Duration = Duration.ofDays(30)
const val HOURLY_USAGE_RETENTION_WEEKS = 8L

class DataRetention(
    private val clock: Clock,
    private val nudgeDao: NudgeDao,
    private val usageDao: UsageDao,
) {

    suspend fun purge() {
        nudgeDao.deleteBefore(clock.instant().minus(NUDGE_LOG_RETENTION).toEpochMilli())
        usageDao.deleteHourlyUsageBefore(LocalDate.now(clock).minusWeeks(HOURLY_USAGE_RETENTION_WEEKS).toString())
    }
}
