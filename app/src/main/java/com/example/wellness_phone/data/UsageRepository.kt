package com.example.wellness_phone.data

import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

class UsageRepository(private val dao: UsageDao) {

    suspend fun insertEvents(events: List<UsageEventEntity>) = dao.insertEvents(events)

    // addedMinutes are increments, not totals: each row's minutes are added to that hour's bucket.
    suspend fun recordPoll(events: List<UsageEventEntity>, addedMinutes: List<HourlyUsageEntity>) =
        dao.recordPoll(events, addedMinutes)

    suspend fun deleteEventsBefore(cutoff: Instant): Int = dao.deleteEventsBefore(cutoff.toEpochMilli())

    // queryEvents(begin, ...) includes begin, so resume 1 ms after the newest stored event to not re-read it.
    suspend fun nextPollStart(): Instant? = dao.latestEventMillis()?.plus(1)?.let(Instant::ofEpochMilli)

    // Half-open range [from, to), ordered by time.
    suspend fun eventsBetween(from: Instant, to: Instant): List<UsageEventEntity> =
        dao.eventsBetween(from.toEpochMilli(), to.toEpochMilli())

    // The caller passes today from the injected Clock; re-subscribe after midnight.
    fun observeHourlyUsageOn(date: LocalDate): Flow<List<HourlyUsageEntity>> =
        dao.observeHourlyUsageOn(date.toString())

    // Both dates inclusive.
    suspend fun hourlyUsageBetween(from: LocalDate, to: LocalDate): List<HourlyUsageEntity> =
        dao.hourlyUsageBetween(from.toString(), to.toString())

    // The inverse of recordPoll's minutes, for removing rows that were added earlier (demo data).
    suspend fun subtractMinutes(rows: List<HourlyUsageEntity>) = dao.subtractMinutes(rows)

    suspend fun addMinutes(date: LocalDate, hour: Int, packageName: String, minutes: Double) =
        dao.addMinutes(date.toString(), hour, packageName, minutes)
}
