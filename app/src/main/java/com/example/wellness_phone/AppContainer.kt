package com.example.wellness_phone

import android.content.Context
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.NotificationBudget
import com.example.wellness_phone.data.NudgeRepository
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.location.PlatformLocationProvider
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.data.repository.GymQuestRepository
import com.example.wellness_phone.data.repository.PreferencesRepository
import com.example.wellness_phone.data.repository.QuestRepository
import com.example.wellness_phone.data.repository.RoomPreferencesRepository
import com.example.wellness_phone.demo.DemoMode
import com.example.wellness_phone.headsup.DefaultHeadsUpSettings
import com.example.wellness_phone.headsup.DefaultTaggedApps
import com.example.wellness_phone.headsup.HeadsUpSettingsSource
import com.example.wellness_phone.nudge.AppOpenTracker
import com.example.wellness_phone.nudge.DefaultNudgeSettings
import com.example.wellness_phone.nudge.NudgeDetector
import com.example.wellness_phone.nudge.NudgeSettingsSource
import com.example.wellness_phone.nudge.NudgeSnooze
import com.example.wellness_phone.nudge.NudgeTaskSource
import com.example.wellness_phone.nudge.PlaceholderTaskSource
import com.example.wellness_phone.nudge.appDisplayName
import com.example.wellness_phone.time.MovableClock
import com.example.wellness_phone.winddown.DefaultWindDownSettings
import com.example.wellness_phone.winddown.WindDownController
import com.example.wellness_phone.winddown.WindDownSettingsSource
import com.example.wellness_phone.winddown.createWindDownController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import java.time.ZoneId

private val APP_ZONE: ZoneId = ZoneId.of("Europe/Bucharest")

class AppContainer(private val context: Context) {
    // Demo mode sets movableClock.offset; everything else just reads clock.
    val movableClock = MovableClock(Clock.system(APP_ZONE))
    val clock: Clock = movableClock

    val database: AppDatabase by lazy { AppDatabase.create(context) }
    val usageRepository: UsageRepository by lazy { UsageRepository(database.usageDao()) }
    val nudgeRepository: NudgeRepository by lazy { NudgeRepository(database.nudgeDao()) }

    val questRepository: QuestRepository by lazy {
        GymQuestRepository(
            searchClient = AzureMapsSearchClient(BuildConfig.AZURE_MAPS_KEY),
            completionDao = database.taskCompletionDao(),
            clock = clock,
        )
    }

    val locationProvider: LocationProvider by lazy { PlatformLocationProvider(context) }

    val preferencesRepository: PreferencesRepository by lazy {
        RoomPreferencesRepository(database.interestDao())
    }

    // Badge state for the UI (isDemoDataLoaded) and the monitor's pause switch (isTimeTravelling).
    val demoMode: DemoMode by lazy {
        val prefs = context.getSharedPreferences("demo_mode", Context.MODE_PRIVATE)
        DemoMode(prefs, usageRepository, movableClock, DefaultTaggedApps)
    }

    // For writes that must finish after the screen that started them closes.
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Temporary sources: settings come from #4/#5, tasks from #12.
    val nudgeSettings: NudgeSettingsSource = DefaultNudgeSettings
    val nudgeTaskSource: NudgeTaskSource = PlaceholderTaskSource
    val nudgeSnooze = NudgeSnooze()
    val appOpens = AppOpenTracker()
    val headsUpSettings: HeadsUpSettingsSource = DefaultHeadsUpSettings
    val windDownSettings: WindDownSettingsSource = DefaultWindDownSettings
    val windDown: WindDownController by lazy { createWindDownController(context, this) }
    val nudgeDetector: NudgeDetector by lazy {
        NudgeDetector(usageRepository, nudgeRepository, nudgeSettings, nudgeSnooze, appOpens, clock.zone) {
            appDisplayName(context.packageManager, it)
        }
    }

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
