package com.example.wellness_phone.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageDao {
    @Insert
    suspend fun insertEvents(events: List<UsageEventEntity>)

    // Events and the minutes they produced are stored together, so a restart never re-reads events whose minutes were already added.
    @Transaction
    suspend fun recordPoll(events: List<UsageEventEntity>, addedMinutes: List<HourlyUsageEntity>) {
        insertEvents(events)
        addedMinutes.forEach { addMinutes(it.date, it.hour, it.packageName, it.minutes) }
    }

    // The newest event is always kept: nextPollStart resumes from it, and an empty table would start a second backfill.
    @Query("DELETE FROM usage_events WHERE at_millis < :cutoffMillis AND at_millis < (SELECT MAX(at_millis) FROM usage_events)")
    suspend fun deleteEventsBefore(cutoffMillis: Long): Int

    @Query("SELECT MAX(at_millis) FROM usage_events")
    suspend fun latestEventMillis(): Long?

    // id breaks ties so events with the same timestamp keep their insert order.
    @Query("SELECT * FROM usage_events WHERE at_millis >= :fromMillis AND at_millis < :toMillis ORDER BY at_millis, id")
    suspend fun eventsBetween(fromMillis: Long, toMillis: Long): List<UsageEventEntity>

    @Query("SELECT * FROM hourly_usage WHERE date = :date ORDER BY hour, package_name")
    fun observeHourlyUsageOn(date: String): Flow<List<HourlyUsageEntity>>

    @Query("SELECT * FROM hourly_usage WHERE date >= :fromDate AND date <= :toDate ORDER BY date, hour, package_name")
    suspend fun hourlyUsageBetween(fromDate: String, toDate: String): List<HourlyUsageEntity>

    @Query("DELETE FROM hourly_usage WHERE date < :cutoffDate")
    suspend fun deleteHourlyUsageBefore(cutoffDate: String): Int

    // Insert-then-update instead of SQLite UPSERT, which needs SQLite 3.24 (API 30) and minSdk is 24.
    @Transaction
    suspend fun addMinutes(date: String, hour: Int, packageName: String, minutes: Double) {
        insertHourIfMissing(HourlyUsageEntity(date, hour, packageName, minutes = 0.0))
        incrementMinutes(date, hour, packageName, minutes)
    }

    // Undoes recordPoll's minutes (demo data); a row left with no minutes is deleted, real minutes in the same hour stay.
    @Transaction
    suspend fun subtractMinutes(rows: List<HourlyUsageEntity>) {
        rows.forEach {
            incrementMinutes(it.date, it.hour, it.packageName, -it.minutes)
            deleteHourIfEmpty(it.date, it.hour, it.packageName)
        }
    }

    // Below a thousandth of a minute counts as empty, so floating-point leftovers do not keep a row alive.
    @Query("DELETE FROM hourly_usage WHERE date = :date AND hour = :hour AND package_name = :packageName AND minutes < 0.001")
    suspend fun deleteHourIfEmpty(date: String, hour: Int, packageName: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHourIfMissing(hour: HourlyUsageEntity)

    @Query("UPDATE hourly_usage SET minutes = minutes + :minutes WHERE date = :date AND hour = :hour AND package_name = :packageName")
    suspend fun incrementMinutes(date: String, hour: Int, packageName: String, minutes: Double)
}
