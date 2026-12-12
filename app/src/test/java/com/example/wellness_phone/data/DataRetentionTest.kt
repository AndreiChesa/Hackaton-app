package com.example.wellness_phone.data

import com.example.wellness_phone.detection.FlagReason
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class DataRetentionTest {

    private lateinit var database: AppDatabase
    private lateinit var retention: DataRetention

    // TEST_NOW in Europe/Bucharest.
    private val today = LocalDate.of(2026, 12, 12)

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        retention = DataRetention(TEST_CLOCK, database.nudgeDao(), database.usageDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun nudgesOlderThanThirtyDaysAreDeleted() = runBlocking {
        val cutoff = TEST_NOW.minus(NUDGE_LOG_RETENTION).toEpochMilli()
        insertNudgeAt(cutoff - 1)
        insertNudgeAt(cutoff)
        insertNudgeAt(TEST_NOW.toEpochMilli())

        retention.purge()

        assertEquals(listOf(cutoff, TEST_NOW.toEpochMilli()), database.nudgeDao().nudgesSince(0).map { it.atMillis })
    }

    @Test
    fun hourlyUsageOlderThanEightWeeksIsDeleted() = runBlocking {
        val oldestKept = today.minusWeeks(HOURLY_USAGE_RETENTION_WEEKS)
        listOf(oldestKept.minusDays(1), oldestKept, today).forEach {
            database.usageDao().addMinutes(it.toString(), hour = 21, packageName = "app.a", minutes = 1.0)
        }

        retention.purge()

        val kept = database.usageDao().hourlyUsageBetween("0000-01-01", "9999-12-31").map { it.date }
        assertEquals(listOf("2026-10-17", "2026-12-12"), kept)
    }

    private suspend fun insertNudgeAt(atMillis: Long) {
        database.nudgeDao().insert(NudgeLogEntity(packageName = "app.a", reason = FlagReason.RISKY_HOUR.name, atMillis = atMillis))
    }
}
