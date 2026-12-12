package com.example.wellness_phone.headsup

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import androidx.room.Room
import com.example.wellness_phone.AppLaunch
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.NotificationBudget
import com.example.wellness_phone.data.NotificationKind
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.detection.APP_A
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.nudge.PLACEHOLDER_TASKS
import com.example.wellness_phone.time.MovableClock
import com.example.wellness_phone.viewmodel.MainTab
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.Clock
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class HeadsUpSchedulerTest {

    private lateinit var database: AppDatabase
    private lateinit var budget: NotificationBudget
    private lateinit var settings: SettingsRepository
    private lateinit var tasks: TasksRepository
    private val clock = MovableClock(Clock.fixed(at("11:55"), ZONE))
    private val app = RuntimeEnvironment.getApplication()

    @Before
    fun setUp(): Unit = runBlocking {
        database = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        budget = NotificationBudget(database.notificationLogDao(), clock)
        settings = SettingsRepository(database.settingsDao()) { "install-1" }
        tasks = TasksRepository(database.taskDao(), clock)
        settings.setTaggedApps(listOf(TaggedAppEntity(APP_A, "A")))
        // Last Monday: two risky windows, 12:00 and 18:00.
        val usage = UsageRepository(database.usageDao())
        usage.addMinutes(LocalDate.of(2026, 12, 7), 12, APP_A, 30.0)
        usage.addMinutes(LocalDate.of(2026, 12, 7), 18, APP_A, 30.0)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun scheduler(lastSeenPlaces: List<String> = emptyList()) = HeadsUpScheduler(
        app, LearnedRiskyWindows(UsageRepository(database.usageDao()), settings, clock), settings, tasks, budget, clock,
        lastSeenPlaces = { lastSeenPlaces },
    )

    private fun turnOn() = runBlocking { settings.updateSettings { it.copy(headsUpEnabled = true) } }

    private fun headsUpsToday() = runBlocking { budget.shownToday(NotificationKind.HEADS_UP) }

    private fun shownActionTitles(): List<String> {
        val manager = app.getSystemService(NotificationManager::class.java)
        val notification: Notification = shadowOf(manager).allNotifications.single()
        return notification.actions.map { it.title.toString() }
    }

    @Test
    fun headsUpIsOffByDefault() = runBlocking {
        scheduler().checkNow()

        assertEquals(0, headsUpsToday())
    }

    @Test
    fun atMostOneHeadsUpADayWhenTurnedOn() = runBlocking {
        turnOn()
        val enabled = scheduler()

        enabled.checkNow()
        clock.setTo(at("17:55"))
        enabled.checkNow()

        assertEquals(1, headsUpsToday())
    }

    @Test
    fun switchTurnedOffAgainStopsTheHeadsUp() = runBlocking {
        turnOn()
        settings.updateSettings { it.copy(headsUpEnabled = false) }

        scheduler().checkNow()

        assertEquals(0, headsUpsToday())
    }

    @Test
    fun appsMissingFromTheTaggedTableGiveNoHeadsUp() = runBlocking {
        turnOn()
        settings.setTaggedApps(listOf(TaggedAppEntity("com.example.other", "Other")))

        scheduler().checkNow()

        assertEquals(0, headsUpsToday())
    }

    @Test
    fun emptyTaggedTableFallsBackToTheDefaultApps() = runBlocking {
        turnOn()
        settings.setTaggedApps(emptyList())
        UsageRepository(database.usageDao()).addMinutes(LocalDate.of(2026, 12, 7), 12, "com.instagram.android", 30.0)

        scheduler().checkNow()

        assertEquals(1, headsUpsToday())
    }

    @Test
    fun offersTheUsersActiveTasks() = runBlocking {
        turnOn()
        tasks.addTask("Water the plants", durationMinutes = 5)
        tasks.addTask("Practice guitar", durationMinutes = 15)

        scheduler().checkNow()

        assertEquals(listOf("Water the plants", "Practice guitar", "Not now"), shownActionTitles())
    }

    @Test
    fun offersPlaceholdersWhenTheUserHasNoTasks() = runBlocking {
        turnOn()

        scheduler().checkNow()

        val expected = PLACEHOLDER_TASKS.take(2).map { it.title } + "Not now"
        assertEquals(expected, shownActionTitles())
    }

    @Test
    fun offersPlacesFromTheLastMapVisitWhenTheUserHasNoTasks() = runBlocking {
        turnOn()

        scheduler(lastSeenPlaces = listOf("Bianco Milano", "Central Park")).checkNow()

        assertEquals(listOf("Go to Bianco Milano", "Go to Central Park", "Not now"), shownActionTitles())
    }

    @Test
    fun notCountedAsShownWhenNotificationsAreOff() = runBlocking {
        turnOn()
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)

        scheduler().checkNow()

        assertEquals(0, headsUpsToday())
    }

    @Test
    fun taskButtonsOpenTheTasksTabAndDismissTheHeadsUp() = runBlocking {
        turnOn()
        tasks.addTask("Water the plants", durationMinutes = 5)

        scheduler().checkNow()

        val manager = app.getSystemService(NotificationManager::class.java)
        val taskButton = shadowOf(manager).allNotifications.single().actions.first()
        val opened = shadowOf(taskButton.actionIntent).savedIntent
        assertEquals(MainTab.TASKS, AppLaunch.tabFrom(opened))
        assertEquals(NotificationIds.HEADS_UP, AppLaunch.notificationToDismiss(opened))
    }

    // The scheduler's clock is fixed at another time, like a clock moved for a demo.
    @Test
    fun theNotificationTimeIsRealTimeNotTheMovedClock() = runBlocking {
        turnOn()
        val before = System.currentTimeMillis()

        scheduler().checkNow()

        val manager = app.getSystemService(NotificationManager::class.java)
        val shownAt = shadowOf(manager).allNotifications.single().`when`
        assertTrue(shownAt in before..System.currentTimeMillis())
    }
}
