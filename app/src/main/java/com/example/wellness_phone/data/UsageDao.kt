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

    @Query("SELECT MAX(at_millis) FROM usage_events")
    suspend fun latestEventMillis(): Long?

    // id breaks ties so events with the same timestamp keep their insert order.
    @Query("SELECT * FROM usage_events WHERE at_millis >= :fromMillis AND at_millis < :toMillis ORDER BY at_millis, id")
    suspend fun eventsBetween(fromMillis: Long, toMillis: Long): List<UsageEventEntity>

    @Query("SELECT * FROM hourly_usage WHERE date = :date ORDER BY hour, package_name")
    fun observeHourlyUsageOn(date: String): Flow<List<HourlyUsageEntity>>

    @Query("SELECT * FROM hourly_usage WHERE date >= :fromDate AND date <= :toDate ORDER BY date, hour, package_name")
    suspend fun hourlyUsageBetween(fromDate: String, toDate: String): List<HourlyUsageEntity>

    // Insert-then-update instead of SQLite UPSERT, which needs SQLite 3.24 (API 30) and minSdk is 24.
    @Transaction
    suspend fun addMinutes(date: String, hour: Int, packageName: String, minutes: Double) {
        insertHourIfMissing(HourlyUsageEntity(date, hour, packageName, minutes = 0.0))
        incrementMinutes(date, hour, packageName, minutes)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHourIfMissing(hour: HourlyUsageEntity)

    @Query("UPDATE hourly_usage SET minutes = minutes + :minutes WHERE date = :date AND hour = :hour AND package_name = :packageName")
    suspend fun incrementMinutes(date: String, hour: Int, packageName: String, minutes: Double)
}
