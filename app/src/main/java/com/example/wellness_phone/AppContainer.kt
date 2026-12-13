package com.example.wellness_phone

import android.content.Context
import androidx.room.withTransaction
import com.example.wellness_phone.backend.BackendClient
import com.example.wellness_phone.backend.BackendRequests
import com.example.wellness_phone.data.ApiCacheRepository
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.DataRetention
import com.example.wellness_phone.data.LearnedRiskyWindows
import com.example.wellness_phone.data.NotificationBudget
import com.example.wellness_phone.data.NudgeRepository
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.StreakRepository
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.UsageHistoryChanges
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.location.PlatformLocationProvider
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.data.repository.GymQuestRepository
import com.example.wellness_phone.data.repository.PreferencesRepository
import com.example.wellness_phone.data.repository.QuestRepository
import com.example.wellness_phone.data.repository.SettingsPreferencesRepository
import com.example.wellness_phone.demo.DemoMode
import com.example.wellness_phone.demo.DemoTaskSeeder
import com.example.wellness_phone.headsup.HeadsUpScheduler
import com.example.wellness_phone.monitor.loggingExceptionHandler
import com.example.wellness_phone.nudge.AppOpenTracker
import com.example.wellness_phone.nudge.NudgeDetector
import com.example.wellness_phone.nudge.NudgeSettingsSource
import com.example.wellness_phone.nudge.StoredNudgeSettings
import com.example.wellness_phone.nudge.appDisplayName
import com.example.wellness_phone.streak.StreakTracker
import com.example.wellness_phone.time.MovableClock
import com.example.wellness_phone.winddown.WindDownController
import com.example.wellness_phone.winddown.createWindDownController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.ZoneId

private const val TAG = "AppContainer"

class AppContainer(private val context: Context) {
    // Demo mode sets movableClock.offset; everything else just reads clock. Days and hours follow the phone's zone,
    // read again each time, so a zone change applies at once.
    val movableClock = MovableClock(Clock.systemUTC(), ZoneId::systemDefault)
    val clock: Clock = movableClock

    val database: AppDatabase by lazy { AppDatabase.create(context) }
    val usageRepository: UsageRepository by lazy { UsageRepository(database.usageDao()) }
    val nudgeRepository: NudgeRepository by lazy { NudgeRepository(database.nudgeDao()) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(database.settingsDao()) }
    val tasksRepository: TasksRepository by lazy { TasksRepository(database.taskDao(), clock) }
    val streakRepository: StreakRepository by lazy { StreakRepository(database.streakDao(), clock) }
    val streakTracker: StreakTracker by lazy { StreakTracker(tasksRepository, settingsRepository, clock) }
    val apiCacheRepository: ApiCacheRepository by lazy { ApiCacheRepository(database.apiCacheDao(), clock) }
    val usageHistoryChanges = UsageHistoryChanges()
    val learnedRiskyWindows: LearnedRiskyWindows by lazy { LearnedRiskyWindows(usageRepository, settingsRepository, clock) }

    val questRepository: QuestRepository by lazy {
        GymQuestRepository(AzureMapsSearchClient(BuildConfig.AZURE_MAPS_KEY))
    }

    val locationProvider: LocationProvider by lazy { PlatformLocationProvider(context) }

    val preferencesRepository: PreferencesRepository by lazy {
        SettingsPreferencesRepository(settingsRepository)
    }

    // All repository writes inside block commit together or not at all.
    suspend fun <T> inTransaction(block: suspend () -> T): T = database.withTransaction(block)

    // Badge state for the UI (isDemoDataLoaded) and the monitor's pause switch (isTimeTravelling).
    val demoMode: DemoMode by lazy {
        val prefs = context.getSharedPreferences("demo_mode", Context.MODE_PRIVATE)
        DemoMode(prefs, usageRepository, settingsRepository, learnedRiskyWindows, movableClock, DemoTaskSeeder(database, prefs, clock), usageHistoryChanges)
    }

    // For writes that must finish after the screen that started them closes.
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + loggingExceptionHandler(TAG))

    fun purgeOldDataInBackground() {
        appScope.launch { DataRetention(clock, database.nudgeDao(), database.usageDao()).purge() }
    }

    // A restart drops time travel but keeps "Turn off" taps made on the moved clock; those dated ahead of real time
    // would leave the next jump in colour, so they are forgotten when the process starts (on real time).
    fun forgetWindDownEndsAheadInBackground() {
        appScope.launch { windDown.forgetEndsAfter(movableClock.realInstant()) }
    }

    val nudgeSettings: NudgeSettingsSource by lazy { StoredNudgeSettings(settingsRepository, streakRepository) }
    val appOpens = AppOpenTracker()
    val headsUp: HeadsUpScheduler by lazy {
        HeadsUpScheduler(context, learnedRiskyWindows, settingsRepository, tasksRepository, notificationBudget, clock)
    }
    val windDown: WindDownController by lazy { createWindDownController(context, this) }
    val nudgeDetector: NudgeDetector by lazy {
        NudgeDetector(usageRepository, usageHistoryChanges, nudgeRepository, nudgeSettings, appOpens, { clock.zone }, context.resources) {
            appDisplayName(context, it)
        }
    }

    // Called ahead of time by Tasks (#12) and Profile (#18), never when a pause screen appears.
    val backendClient: BackendClient by lazy {
        BackendClient(BuildConfig.API_BASE_URL, BuildConfig.API_KEY, apiCacheRepository, seedBody = ::sampleResponse)
    }
    val backendRequests: BackendRequests by lazy {
        BackendRequests(usageRepository, settingsRepository, tasksRepository, streakRepository, nudgeSettings, clock)
    }

    // The reviewed sample answers from the backend repo, shown until the first successful call.
    private fun sampleResponse(endpoint: String): String? =
        runCatching { context.assets.open("backend$endpoint.json").bufferedReader().use { it.readText() } }.getOrNull()

    // Every app notification goes through this budget (max 3 per usage day, issue #1).
    val notificationBudget: NotificationBudget by lazy { NotificationBudget(database.notificationLogDao(), clock) }

    private val foregroundPackageState = MutableStateFlow<String?>(null)

    // Package in the foreground while the screen is on, null otherwise or when the monitor is not running.
    val currentForegroundPackage: StateFlow<String?> = foregroundPackageState.asStateFlow()

    fun reportForegroundPackage(packageName: String?) {
        foregroundPackageState.value = packageName
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as WellnessApp).container
