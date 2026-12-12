package com.example.wellness_phone.ui.onboarding

import android.content.Context
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.installedLauncherApps
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.DetectionThresholds.TASK_DURATION_CHOICES_MINUTES
import com.example.wellness_phone.detection.bedtimeChoices
import com.example.wellness_phone.detection.windDownFor
import com.example.wellness_phone.monitor.MonitorStarter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

private const val TAG = "Onboarding"

// Choices stay in memory (and in the saved state) and are written in one go on the last screen.
class OnboardingViewModel(
    private val settingsRepository: SettingsRepository,
    private val tasksRepository: TasksRepository,
    // Runs the finish writes as one database transaction, so a kill mid-finish leaves nothing half saved.
    private val inTransaction: suspend (suspend () -> Unit) -> Unit,
    private val loadInstalledApps: suspend () -> List<InstalledApp>,
    private val startMonitor: () -> Unit,
    private val savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val mutableState = MutableStateFlow(restoreDraft(savedState))
    val state: StateFlow<OnboardingUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch { mutableState.collect { saveDraft(it, savedState) } }
    }

    fun next() {
        val current = mutableState.value
        if (!current.canContinue) return
        val nextStep = OnboardingStep.entries.getOrNull(current.step.ordinal + 1) ?: return
        mutableState.update { it.copy(step = nextStep) }
    }

    // While saving, and after, going back would only change choices that are already written.
    fun back() {
        if (mutableState.value.finishing) return
        val previousStep = OnboardingStep.entries.getOrNull(mutableState.value.step.ordinal - 1) ?: return
        mutableState.update { it.copy(step = previousStep) }
    }

    suspend fun loadApps() {
        if (mutableState.value.appsLoaded) return
        val apps = loadInstalledApps()
        mutableState.update { it.copy(installedApps = apps, appsLoaded = true) }
    }

    fun toggleApp(packageName: String) = mutableState.update {
        val tagged = if (packageName in it.taggedPackages) it.taggedPackages - packageName else it.taggedPackages + packageName
        it.copy(taggedPackages = tagged)
    }

    fun addInterest(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        mutableState.update { state ->
            val alreadyThere = state.interests.any { it.equals(trimmed, ignoreCase = true) }
            if (alreadyThere) state else state.copy(interests = state.interests + trimmed)
        }
    }

    fun removeInterest(name: String) = mutableState.update { it.copy(interests = it.interests - name) }

    fun addTask(title: String, durationMinutes: Int) {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || durationMinutes !in TASK_DURATION_CHOICES_MINUTES) return
        mutableState.update { it.copy(tasks = it.tasks + DraftTask(trimmed, durationMinutes)) }
    }

    fun removeTask(task: DraftTask) = mutableState.update { it.copy(tasks = it.tasks - task) }

    fun setBedtime(bedtime: LocalTime) {
        if (bedtime !in bedtimeChoices()) return
        mutableState.update { it.copy(bedtime = bedtime) }
    }

    fun onPermissionRequested(kind: PermissionKind) =
        mutableState.update { it.copy(requestedPermissions = it.requestedPermissions + kind) }

    // Called on every return to the screen: a restricted toggle that is still off after a try gets the help text.
    fun onPermissionsRead(granted: Set<PermissionKind>) = mutableState.update {
        val stillBlocked = (it.requestedPermissions intersect RESTRICTABLE_PERMISSIONS) - granted
        it.copy(
            grantedPermissions = granted,
            restrictedHelpShown = (it.restrictedHelpShown + stillBlocked) - granted,
        )
    }

    fun skipPermission(kind: PermissionKind) =
        mutableState.update { it.copy(skippedPermissions = it.skippedPermissions + kind) }

    fun showRestrictedHelp(kind: PermissionKind) =
        mutableState.update { it.copy(restrictedHelpShown = it.restrictedHelpShown + kind) }

    fun onFinishClicked() {
        viewModelScope.launch { finish() }
    }

    /** Saves every choice, marks onboarding done and starts the monitor; false when it cannot, failed or already did. */
    suspend fun finish(): Boolean {
        val draft = mutableState.value
        val bedtime = draft.bedtime
        if (!draft.hasRequiredChoices || bedtime == null || draft.finishing) return false
        mutableState.update { it.copy(finishing = true, finishProblem = null) }
        if (!save(draft, bedtime)) return false
        startMonitorOrReport()
        return true
    }

    // Onboarding is already saved here, so only the monitor start is tried again.
    fun retryMonitorStart() = startMonitorOrReport()

    fun dismissFinishProblem() = mutableState.update { it.copy(finishProblem = null) }

    // A failed save keeps every choice in memory, so "Try again" needs nothing retyped.
    private suspend fun save(draft: OnboardingUiState, bedtime: LocalTime): Boolean = try {
        inTransaction { saveAll(draft, bedtime) }
        true
    } catch (cancelled: CancellationException) {
        mutableState.update { it.copy(finishing = false) }
        throw cancelled
    } catch (failed: Exception) {
        Log.w(TAG, "Onboarding not saved", failed)
        mutableState.update { it.copy(finishing = false, finishProblem = FinishProblem.NOT_SAVED) }
        false
    }

    private fun startMonitorOrReport() {
        val problem = try {
            startMonitor()
            null
        } catch (failed: RuntimeException) {
            Log.w(TAG, "Monitor not started", failed)
            FinishProblem.MONITOR_NOT_STARTED
        }
        mutableState.update { it.copy(finishProblem = problem) }
    }

    // onboardingDone is written last, after everything it depends on.
    private suspend fun saveAll(draft: OnboardingUiState, bedtime: LocalTime) {
        saveChoices(draft)
        settingsRepository.updateSettings {
            it.copy(
                windDownTime = windDownFor(bedtime).format(CLOCK_TIME_FORMAT),
                // The budget is no longer chosen in onboarding (the feature was cut); the stored default stays as before.
                dailyBudgetMinutes = DetectionThresholds.DEFAULT_DAILY_BUDGET_MINUTES,
                onboardingDone = true,
            )
        }
    }

    private suspend fun saveChoices(draft: OnboardingUiState) {
        val labels = draft.installedApps.associate { it.packageName to it.label }
        settingsRepository.setTaggedApps(
            draft.taggedPackages.map { TaggedAppEntity(it, labels[it] ?: it) },
        )
        draft.interests.forEach { settingsRepository.addInterest(it) }
        draft.tasks.forEach { tasksRepository.addTask(it.title, it.durationMinutes, source = TaskSource.OWN) }
    }

    companion object {
        fun factory(context: Context) = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val container = appContext.appContainer
                OnboardingViewModel(
                    settingsRepository = container.settingsRepository,
                    tasksRepository = container.tasksRepository,
                    inTransaction = { writes -> container.inTransaction(writes) },
                    loadInstalledApps = { withContext(Dispatchers.IO) { installedLauncherApps(appContext) } },
                    startMonitor = { MonitorStarter.startIfReady(appContext, onboardingDone = true) },
                    savedState = createSavedStateHandle(),
                )
            }
        }
    }
}
