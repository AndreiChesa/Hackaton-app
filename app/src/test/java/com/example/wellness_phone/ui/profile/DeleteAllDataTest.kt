package com.example.wellness_phone.ui.profile

import android.content.Context
import androidx.core.content.edit
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TEST_CLOCK
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DeleteAllDataTest {

    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var tasks: TasksRepository
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        settings = SettingsRepository(database.settingsDao())
        tasks = TasksRepository(database.taskDao(), TEST_CLOCK)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun everyTableIsEmptiedAndOnboardingStartsAgain() = runBlocking {
        settings.updateSettings { it.copy(onboardingDone = true, windDownTime = "22:00") }
        val oldInstallId = settings.settings().installId
        settings.setTaggedApps(listOf(TaggedAppEntity("video", "Video")))
        settings.addInterest("Climbing")
        tasks.addTask("Stretch", 10)

        deleteAllData(database, emptyList(), settings)

        val fresh = settings.settings()
        assertFalse(fresh.onboardingDone)
        assertEquals(null, fresh.windDownTime)
        assertNotEquals(oldInstallId, fresh.installId)
        assertTrue(settings.observeTaggedApps().first().isEmpty())
        assertTrue(settings.observeInterests().first().isEmpty())
        assertTrue(tasks.observeActiveTasks().first().isEmpty())
    }

    @Test
    fun preferencesAreCleared() = runBlocking {
        val prefs = context.getSharedPreferences("wind_down", Context.MODE_PRIVATE)
        prefs.edit(commit = true) { putBoolean("forced_on", true) }

        deleteAllData(database, listOf(prefs), settings)

        assertTrue(prefs.all.isEmpty())
    }

    @Test
    fun everyPreferenceFileTheAppWroteIsFound() {
        context.getSharedPreferences("demo_mode", Context.MODE_PRIVATE).edit(commit = true) { putBoolean("seeded", true) }

        val found = appPreferenceFiles(context)

        assertTrue(found.any { it.getBoolean("seeded", false) })
    }
}
