package com.example.wellness_phone

import android.content.Context
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.NotificationBudget
import com.example.wellness_phone.data.UsageRepository
import com.example.wellness_phone.time.MovableClock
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
