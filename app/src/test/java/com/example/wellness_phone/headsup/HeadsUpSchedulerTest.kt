package com.example.wellness_phone.headsup

import androidx.room.Room
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.NotificationBudget
import com.example.wellness_phone.data.NotificationKind
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Clock
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class HeadsUpSchedulerTest {

    private lateinit var database: AppDatabase
    private lateinit var budget: NotificationBudget
    private val clock = MovableClock(Clock.fixed(at("11:55"), ZONE))

    @Before
    fun setUp(): Unit = runBlocking {
        database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        budget = NotificationBudget(database.notificationLogDao(), clock)
        // Last Monday: two risky windows, 12:00 and 18:00.
        val usage = UsageRepository(database.usageDao())
        usage.addMinutes(LocalDate.of(2026, 12, 7), 12, APP_A, 30.0)
        usage.addMinutes(LocalDate.of(2026, 12, 7), 18, APP_A, 30.0)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun scheduler(settings: HeadsUpSettingsSource = DefaultHeadsUpSettings) = HeadsUpScheduler(
        RuntimeEnvironment.getApplication(), UsageRepository(database.usageDao()), budget, clock,
        taggedApps = { setOf(APP_A) }, settings = settings,
    )

    private fun headsUpsToday() = runBlocking { budget.shownToday(NotificationKind.HEADS_UP) }

    @Test
    fun headsUpIsOffByDefault() = runBlocking {
        scheduler().checkNow()

        assertEquals(0, headsUpsToday())
    }

    @Test
    fun atMostOneHeadsUpADayWhenTurnedOn() = runBlocking {
        val enabled = scheduler(settings = { true })

        enabled.checkNow()
        clock.setTo(at("17:55"))
        enabled.checkNow()

        assertEquals(1, headsUpsToday())
    }
}
