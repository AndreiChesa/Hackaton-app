package com.example.wellness_phone

import android.content.Context
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.location.PlatformLocationProvider
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.data.repository.GymQuestRepository
import com.example.wellness_phone.data.repository.PreferencesRepository
import com.example.wellness_phone.data.repository.QuestRepository
import com.example.wellness_phone.data.repository.RoomPreferencesRepository
import com.example.wellness_phone.time.MovableClock
import java.time.Clock
import java.time.ZoneId

private val APP_ZONE: ZoneId = ZoneId.of("Europe/Bucharest")

class AppContainer(private val context: Context) {
    // Demo mode sets movableClock.offset; everything else just reads clock.
    val movableClock = MovableClock(Clock.system(APP_ZONE))
    val clock: Clock = movableClock

    val database: AppDatabase by lazy { AppDatabase.create(context) }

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
}

val Context.appContainer: AppContainer
    get() = (applicationContext as WellnessApp).container
