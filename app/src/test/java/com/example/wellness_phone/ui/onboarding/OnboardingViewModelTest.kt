package com.example.wellness_phone.ui.onboarding

import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.room.withTransaction
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TEST_CLOCK
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.inMemoryDatabase
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.DetectionThresholds.TASK_DURATION_CHOICES_MINUTES
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class OnboardingViewModelTest {

    private lateinit var database: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var tasks: TasksRepository
    private lateinit var viewModel: OnboardingViewModel
    private var monitorStarts = 0
    private var failNextFinish = false
    private var failNextMonitorStart = false

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        settings = SettingsRepository(database.settingsDao())
        tasks = TasksRepository(database.taskDao(), TEST_CLOCK)
        viewModel = viewModelWith(SavedStateHandle())
    }

    private fun viewModelWith(savedState: SavedStateHandle) = OnboardingViewModel(
        settings,
        tasks,
        inTransaction = { writes -> database.withTransaction { writes(); failIfAsked() } },
        loadInstalledApps = { INSTALLED },
        startMonitor = { startMonitorOrFail() },
        savedState = savedState,
    )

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
    fun cannotFinishWithoutAnInterest() = runBlocking {
        viewModel.loadApps()
        viewModel.toggleApp(VIDEO.packageName)
        viewModel.setBedtime(BEDTIME)

        assertFalse(viewModel.finish())
        assertFalse(settings.settings().onboardingDone)
    }

    @Test
    fun cannotLeaveTheAppsInterestsOrEveningStepWithoutAChoice() {
        goTo(OnboardingStep.APPS)
        viewModel.next()
        assertEquals(OnboardingStep.APPS, viewModel.state.value.step)

        viewModel.toggleApp(VIDEO.packageName)
        goTo(OnboardingStep.INTERESTS)
        viewModel.next()
        assertEquals(OnboardingStep.INTERESTS, viewModel.state.value.step)

        viewModel.addInterest("sport")
        goTo(OnboardingStep.EVENING)
        viewModel.next()
        assertEquals(OnboardingStep.EVENING, viewModel.state.value.step)
    }

    @Test
    fun permissionsStepContinuesOnceEachRowIsGrantedOrSkipped() {
        viewModel.toggleApp(VIDEO.packageName)
        viewModel.addInterest("sport")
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

    // A kill anywhere before "Start" leaves nothing half saved, so the next open is onboarding again.
    @Test
    fun nothingIsWrittenBeforeStartSoAnInterruptedOnboardingResumes() = runBlocking {
        chooseRequired()
        viewModel.addTask("Short walk", TASK_DURATION_CHOICES_MINUTES.first())
        viewModel.skipPermission(PermissionKind.LOCATION)
        goTo(OnboardingStep.FINISH)

        assertFalse(settings.settings().onboardingDone)
        assertTrue(settings.observeTaggedApps().first().isEmpty())
        assertTrue(settings.observeInterests().first().isEmpty())
        assertTrue(tasks.observeActiveTasks().first().isEmpty())
    }

    // Once finished it stays finished: a new process reads it back, and later Profile edits keep it.
    @Test
    fun onboardingStaysDoneAfterARestartAndLaterSettingsChanges() = runBlocking {
        chooseRequired()
        viewModel.finish()

        val afterRestart = SettingsRepository(database.settingsDao())
        afterRestart.updateSettings { it.copy(windDownTime = "21:30", headsUpEnabled = true) }

        assertTrue(afterRestart.settings().onboardingDone)
    }

    @Test
    fun tasksAreSavedOnceAsOwnWithTheChosenDuration() = runBlocking {
        chooseRequired()
        viewModel.addTask("  A walk  ", 20)
        viewModel.addTask("Reading", 60)
        viewModel.addTask("   ", 10)
        viewModel.addTask("Wrong duration", 45)

        viewModel.finish()
        viewModel.finish()

        val saved = tasks.observeActiveTasks().first().sortedBy { it.title }
        assertEquals(listOf("A walk" to 20, "Reading" to 60), saved.map { it.title to it.durationMinutes })
        assertTrue(saved.all { it.source == TaskSource.OWN && it.place == null })
    }

    @Test
    fun aFailedSaveKeepsTheChoicesAndARetrySavesTasksOnce() = runBlocking {
        chooseRequired()
        viewModel.addInterest("sport")
        viewModel.addTask("Reading", 30)
        failNextFinish = true

        assertFalse(viewModel.finish())

        val afterFailure = viewModel.state.value
        assertEquals(FinishProblem.NOT_SAVED, afterFailure.finishProblem)
        assertFalse(afterFailure.finishing)
        assertEquals(listOf(DraftTask("Reading", 30)), afterFailure.tasks)
        assertEquals(listOf("sport"), afterFailure.interests)
        assertFalse(settings.settings().onboardingDone)
        assertTrue(tasks.observeActiveTasks().first().isEmpty())
        assertTrue(settings.observeTaggedApps().first().isEmpty())
        assertTrue(settings.observeInterests().first().isEmpty())
        assertEquals(0, monitorStarts)

        assertTrue(viewModel.finish())

        assertNull(viewModel.state.value.finishProblem)
        assertEquals(listOf("Reading"), tasks.observeActiveTasks().first().map { it.title })
        assertTrue(settings.settings().onboardingDone)
        assertEquals(1, monitorStarts)
    }

    @Test
    fun aFailedMonitorStartKeepsOnboardingDoneAndARetryOnlyStartsTheMonitor() = runBlocking {
        chooseRequired()
        viewModel.addTask("Reading", 30)
        failNextMonitorStart = true

        assertTrue(viewModel.finish())

        assertEquals(FinishProblem.MONITOR_NOT_STARTED, viewModel.state.value.finishProblem)
        assertTrue(settings.settings().onboardingDone)
        assertEquals(0, monitorStarts)
        assertFalse(viewModel.finish())

        viewModel.retryMonitorStart()

        assertNull(viewModel.state.value.finishProblem)
        assertEquals(1, monitorStarts)
        assertEquals(listOf("Reading"), tasks.observeActiveTasks().first().map { it.title })
    }

    @Test
    fun continuingAfterAFailedMonitorStartClearsTheMessage() = runBlocking {
        chooseRequired()
        failNextMonitorStart = true
        viewModel.finish()

        viewModel.dismissFinishProblem()

        assertNull(viewModel.state.value.finishProblem)
        assertEquals(0, monitorStarts)
    }

    @Test
    fun backDoesNothingOnceOnboardingIsSaved() = runBlocking {
        chooseRequired()
        PermissionKind.entries.forEach(viewModel::skipPermission)
        goTo(OnboardingStep.FINISH)

        viewModel.finish()
        viewModel.back()

        assertEquals(OnboardingStep.FINISH, viewModel.state.value.step)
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
        viewModel.addInterest("reading")
        viewModel.addInterest("music")
        viewModel.removeInterest("music")

        viewModel.finish()

        assertEquals(listOf("reading", "sport"), settings.observeInterests().first().map { it.name })
    }

    @Test
    fun windDownIsSavedAnHourBeforeBedtimeAndTheBudgetKeepsItsDefault() = runBlocking {
        chooseRequired()
        viewModel.setBedtime(LocalTime.of(0, 30))

        viewModel.finish()

        val saved = settings.settings()
        assertEquals("23:30", saved.windDownTime)
        assertEquals(DetectionThresholds.DEFAULT_DAILY_BUDGET_MINUTES, saved.dailyBudgetMinutes)
    }

    @Test
    fun choicesSurviveTheProcessBeingStopped() = runBlocking {
        val savedState = SavedStateHandle()
        val first = viewModelWith(savedState)
        first.loadApps()
        first.next()
        first.toggleApp(VIDEO.packageName)
        first.addInterest("reading")
        first.addTask("Short walk", TASK_DURATION_CHOICES_MINUTES.first())
        first.setBedtime(BEDTIME)
        first.onPermissionRequested(PermissionKind.OVERLAY)
        first.skipPermission(PermissionKind.LOCATION)
        shadowOf(Looper.getMainLooper()).idle()

        val restored = viewModelWith(savedState).state.value

        assertEquals(OnboardingStep.APPS, restored.step)
        assertEquals(setOf(VIDEO.packageName), restored.taggedPackages)
        assertEquals(listOf("reading"), restored.interests)
        assertEquals(listOf(DraftTask("Short walk", TASK_DURATION_CHOICES_MINUTES.first())), restored.tasks)
        assertEquals(BEDTIME, restored.bedtime)
        assertEquals(setOf(PermissionKind.OVERLAY), restored.requestedPermissions)
        assertEquals(setOf(PermissionKind.LOCATION), restored.skippedPermissions)
        assertTrue(restored.installedApps.isEmpty())
    }

    @Test
    fun anEmptySavedStateStartsAtWelcome() {
        assertEquals(OnboardingUiState(), restoreDraft(SavedStateHandle()))
    }

    @Test
    fun stepProgressCountsTheStepsAfterWelcome() {
        assertNull(stepProgress(OnboardingStep.WELCOME))
        assertEquals(StepProgress(1, 6), stepProgress(OnboardingStep.APPS))
        assertEquals(StepProgress(6, 6), stepProgress(OnboardingStep.FINISH))
    }

    @Test
    fun bedtimeOffTheListIsIgnored() {
        viewModel.setBedtime(LocalTime.of(19, 50))
        assertNull(viewModel.state.value.bedtime)
    }

    @Test
    fun middayBedtimeCanBePicked() {
        viewModel.setBedtime(LocalTime.of(12, 0))

        assertEquals(LocalTime.of(12, 0), viewModel.state.value.bedtime)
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

    @Test
    fun notificationsOpenSettingsOnlyAfterARequestTheSystemNoLongerShows() {
        assertFalse(viewModel.state.value.notificationPromptBlocked(canShowRationale = false))

        viewModel.onPermissionRequested(PermissionKind.NOTIFICATIONS)
        viewModel.onPermissionsRead(emptySet())
        assertFalse(viewModel.state.value.notificationPromptBlocked(canShowRationale = true))
        assertTrue(viewModel.state.value.notificationPromptBlocked(canShowRationale = false))

        viewModel.onPermissionsRead(setOf(PermissionKind.NOTIFICATIONS))
        assertFalse(viewModel.state.value.notificationPromptBlocked(canShowRationale = false))
    }

    private fun chooseRequired() = runBlocking {
        viewModel.loadApps()
        viewModel.toggleApp(VIDEO.packageName)
        viewModel.addInterest("sport")
        viewModel.setBedtime(BEDTIME)
    }

    private fun startMonitorOrFail() {
        if (failNextMonitorStart) {
            failNextMonitorStart = false
            throw IllegalStateException("simulated monitor start failure")
        }
        monitorStarts++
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
