package com.example.wellness_phone.ui.onboarding

import androidx.room.withTransaction
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TEST_CLOCK
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class OnboardingViewModelTest {

    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var tasks: TasksRepository
    private lateinit var viewModel: OnboardingViewModel
    private var monitorStarts = 0
    private var failNextFinish = false

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        settings = SettingsRepository(database.settingsDao())
        tasks = TasksRepository(database.taskDao(), TEST_CLOCK)
        viewModel = OnboardingViewModel(
            settings,
            tasks,
            inTransaction = { writes -> database.withTransaction { writes(); failIfAsked() } },
            loadInstalledApps = { INSTALLED },
            startMonitor = { monitorStarts++ },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun cannotFinishWithoutATaggedApp() = runBlocking {
        viewModel.setBedtime(BEDTIME)

        assertFalse(viewModel.finish())
        assertFalse(settings.settings().onboardingDone)
        assertEquals(0, monitorStarts)
    }

    @Test
    fun cannotFinishWithoutABedtime() = runBlocking {
        viewModel.loadApps()
        viewModel.toggleApp(VIDEO.packageName)

        assertFalse(viewModel.finish())
        assertFalse(settings.settings().onboardingDone)
    }

    @Test
    fun cannotLeaveTheAppsOrEveningStepWithoutAChoice() {
        goTo(OnboardingStep.APPS)
        viewModel.next()
        assertEquals(OnboardingStep.APPS, viewModel.state.value.step)

        viewModel.toggleApp(VIDEO.packageName)
        goTo(OnboardingStep.EVENING)
        viewModel.next()
        assertEquals(OnboardingStep.EVENING, viewModel.state.value.step)
    }

    @Test
    fun permissionsStepContinuesOnceEachRowIsGrantedOrSkipped() {
        viewModel.toggleApp(VIDEO.packageName)
        viewModel.setBedtime(BEDTIME)
        goTo(OnboardingStep.PERMISSIONS)
        assertFalse(viewModel.state.value.canContinue)

        viewModel.onPermissionsRead(setOf(PermissionKind.USAGE_ACCESS, PermissionKind.NOTIFICATIONS))
        (PermissionKind.entries - PermissionKind.USAGE_ACCESS - PermissionKind.NOTIFICATIONS).forEach(viewModel::skipPermission)

        assertTrue(viewModel.state.value.canContinue)
    }

    @Test
    fun finishSetsOnboardingDoneOnceAndStartsTheMonitorOnce() = runBlocking {
        chooseRequired()

        assertTrue(viewModel.finish())
        assertFalse(viewModel.finish())

        assertTrue(settings.settings().onboardingDone)
        assertEquals(1, monitorStarts)
    }

    @Test
    fun tasksAreSavedOnceAsOwnWithTheChosenDuration() = runBlocking {
        chooseRequired()
        viewModel.addTask("  O plimbare  ", 20)
        viewModel.addTask("Citit", 60)
        viewModel.addTask("   ", 10)
        viewModel.addTask("Durată greșită", 45)

        viewModel.finish()
        viewModel.finish()

        val saved = tasks.observeActiveTasks().first().sortedBy { it.title }
        assertEquals(listOf("Citit" to 60, "O plimbare" to 20), saved.map { it.title to it.durationMinutes })
        assertTrue(saved.all { it.source == TaskSource.OWN && it.place == null })
    }

    @Test
    fun aFailedFinishSavesNothingAndARetrySavesTasksOnce() = runBlocking {
        chooseRequired()
        viewModel.addInterest("sport")
        viewModel.addTask("Citit", 30)
        failNextFinish = true

        try {
            viewModel.finish()
            fail("finish should rethrow the failure")
        } catch (expected: IllegalStateException) {
        }

        assertFalse(settings.settings().onboardingDone)
        assertTrue(tasks.observeActiveTasks().first().isEmpty())
        assertTrue(settings.observeTaggedApps().first().isEmpty())
        assertTrue(settings.observeInterests().first().isEmpty())
        assertEquals(0, monitorStarts)

        assertTrue(viewModel.finish())

        assertEquals(listOf("Citit"), tasks.observeActiveTasks().first().map { it.title })
        assertTrue(settings.settings().onboardingDone)
        assertEquals(1, monitorStarts)
    }

    @Test
    fun taggedAppsAreSavedAsChosenWithTheirLabels() = runBlocking {
        chooseRequired()
        viewModel.toggleApp(CHAT.packageName)
        viewModel.toggleApp(CHAT.packageName)
        viewModel.toggleApp(GAME.packageName)

        viewModel.finish()

        val saved = settings.observeTaggedApps().first().map { it.packageName to it.label }
        assertEquals(listOf(GAME.packageName to GAME.label, VIDEO.packageName to VIDEO.label), saved)
    }

    @Test
    fun interestsAreSavedAsChosen() = runBlocking {
        chooseRequired()
        viewModel.addInterest("sport")
        viewModel.addInterest("Sport")
        viewModel.addInterest("lectură")
        viewModel.addInterest("muzică")
        viewModel.removeInterest("muzică")

        viewModel.finish()

        assertEquals(listOf("lectură", "sport"), settings.observeInterests().first().map { it.name })
    }

    @Test
    fun windDownIsSavedAnHourBeforeBedtimeAndBudgetAsChosen() = runBlocking {
        chooseRequired()
        viewModel.setBedtime(LocalTime.of(0, 30))
        viewModel.setDailyBudget(90)

        viewModel.finish()

        val saved = settings.settings()
        assertEquals("23:30", saved.windDownTime)
        assertEquals(90, saved.dailyBudgetMinutes)
    }

    @Test
    fun budgetDefaultsToTwoHoursAndIgnoresValuesOffTheSteps() = runBlocking {
        chooseRequired()
        viewModel.setDailyBudget(100)
        viewModel.setDailyBudget(300)

        viewModel.finish()

        assertEquals(120, settings.settings().dailyBudgetMinutes)
    }

    @Test
    fun bedtimeOutsideTheEveningIsIgnored() {
        viewModel.setBedtime(LocalTime.of(19, 45))
        assertNull(viewModel.state.value.bedtime)

        viewModel.setBedtime(LocalTime.of(4, 0))
        assertNull(viewModel.state.value.bedtime)
    }

    @Test
    fun restrictedHelpShowsWhenAToggleIsStillOffAfterATry() {
        viewModel.onPermissionRequested(PermissionKind.OVERLAY)
        viewModel.onPermissionRequested(PermissionKind.DO_NOT_DISTURB)

        viewModel.onPermissionsRead(emptySet())
        assertEquals(setOf(PermissionKind.OVERLAY), viewModel.state.value.restrictedHelpShown)

        viewModel.onPermissionsRead(setOf(PermissionKind.OVERLAY))
        assertTrue(viewModel.state.value.restrictedHelpShown.isEmpty())
    }

    private fun chooseRequired() = runBlocking {
        viewModel.loadApps()
        viewModel.toggleApp(VIDEO.packageName)
        viewModel.setBedtime(BEDTIME)
    }

    // Fails after every write has run but before the transaction commits, like a kill at the last moment.
    private fun failIfAsked() {
        if (!failNextFinish) return
        failNextFinish = false
        throw IllegalStateException("simulated failure")
    }

    private fun goTo(step: OnboardingStep) {
        repeat(step.ordinal - viewModel.state.value.step.ordinal) { viewModel.next() }
    }

    private companion object {
        val VIDEO = InstalledApp("com.video", "Video")
        val CHAT = InstalledApp("com.chat", "Chat")
        val GAME = InstalledApp("com.game", "Game")
        val INSTALLED = listOf(CHAT, GAME, VIDEO)
        val BEDTIME: LocalTime = LocalTime.of(23, 30)
    }
}
