package com.example.wellness_phone.data

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class UsageRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: UsageRepository

    private val start = Instant.parse("2026-12-12T18:00:00Z")
    private val today = LocalDate.of(2026, 12, 12)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = UsageRepository(database.usageDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun event(secondsAfterStart: Long, type: String, packageName: String?) =
        UsageEventEntity(atMillis = start.plusSeconds(secondsAfterStart).toEpochMilli(), type = type, packageName = packageName)

    @Test
    fun latestEventTimeIsNullWhenEmpty() = runBlocking {
        assertNull(repository.latestEventTime())
    }

    @Test
    fun latestEventTimeIsTheNewestEvent() = runBlocking {
        repository.insertEvents(listOf(event(30, "APP_FOREGROUND", "app.a"), event(10, "SCREEN_ON", null)))

        assertEquals(start.plusSeconds(30), repository.latestEventTime())
    }

    @Test
    fun eventsBetweenIsHalfOpenAndSortedByTime() = runBlocking {
        repository.insertEvents(
            listOf(
                event(60, "APP_BACKGROUND", "app.a"),
                event(0, "APP_FOREGROUND", "app.a"),
                event(120, "SCREEN_OFF", null),
                event(-1, "SCREEN_ON", null),
            ),
        )

        val events = repository.eventsBetween(start, start.plusSeconds(120))

        assertEquals(listOf(0L, 60L), events.map { (it.atMillis - start.toEpochMilli()) / 1000 })
    }

    @Test
    fun screenAndKeyguardEventsKeepOrderAndNullPackage() = runBlocking {
        val inserted = listOf(
            event(0, "SCREEN_ON", null),
            event(0, "KEYGUARD_HIDDEN", null),
            event(5, "APP_FOREGROUND", "app.a"),
            event(5, "KEYGUARD_SHOWN", null),
            event(9, "SCREEN_OFF", null),
        )
        repository.insertEvents(inserted)

        val events = repository.eventsBetween(start, start.plusSeconds(10))

        assertEquals(inserted.map { it.type to it.packageName }, events.map { it.type to it.packageName })
    }

    @Test
    fun addMinutesAccumulatesInOneHourBucket() = runBlocking {
        repository.addMinutes(today, hour = 21, packageName = "app.a", minutes = 2.5)
        repository.addMinutes(today, hour = 21, packageName = "app.a", minutes = 4.0)
        repository.addMinutes(today, hour = 21, packageName = "app.b", minutes = 1.0)
        repository.addMinutes(today, hour = 22, packageName = "app.a", minutes = 3.0)

        val buckets = repository.observeHourlyUsageOn(today).first()

        assertEquals(
            listOf(
                HourlyUsageEntity("2026-12-12", 21, "app.a", 6.5),
                HourlyUsageEntity("2026-12-12", 21, "app.b", 1.0),
                HourlyUsageEntity("2026-12-12", 22, "app.a", 3.0),
            ),
            buckets,
        )
    }

    @Test
    fun observeHourlyUsageOnReturnsOnlyThatDate() = runBlocking {
        repository.addMinutes(today.minusDays(1), hour = 23, packageName = "app.a", minutes = 5.0)
        repository.addMinutes(today, hour = 0, packageName = "app.a", minutes = 1.0)

        val buckets = repository.observeHourlyUsageOn(today).first()

        assertEquals(listOf("2026-12-12"), buckets.map { it.date })
    }

    @Test
    fun hourlyUsageBetweenIncludesBothEnds() = runBlocking {
        repository.addMinutes(today.minusDays(2), hour = 9, packageName = "app.a", minutes = 1.0)
        repository.addMinutes(today.minusDays(1), hour = 9, packageName = "app.a", minutes = 1.0)
        repository.addMinutes(today, hour = 9, packageName = "app.a", minutes = 1.0)

        val buckets = repository.hourlyUsageBetween(today.minusDays(1), today)

        assertEquals(listOf("2026-12-11", "2026-12-12"), buckets.map { it.date })
    }
}
