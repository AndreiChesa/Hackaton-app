package com.example.wellness_phone

import android.content.Context
import com.example.wellness_phone.data.location.FusedLocationProvider
import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.remote.AzureMapsSearchClient
import com.example.wellness_phone.data.repository.DataStorePreferencesRepository
import com.example.wellness_phone.data.repository.GymQuestRepository
import com.example.wellness_phone.data.repository.PreferencesRepository
import com.example.wellness_phone.data.repository.QuestRepository
import com.example.wellness_phone.data.repository.userPreferencesDataStore
import com.example.wellness_phone.time.MovableClock
import java.time.Clock
import java.time.ZoneId

private val APP_ZONE: ZoneId = ZoneId.of("Europe/Bucharest")

class AppContainer(context: Context) {
    // Demo mode sets movableClock.offset; everything else just reads clock.
    val movableClock = MovableClock(Clock.system(APP_ZONE))
    val clock: Clock = movableClock

    val questRepository: QuestRepository by lazy {
        GymQuestRepository(AzureMapsSearchClient(BuildConfig.AZURE_MAPS_KEY))
    }

    val locationProvider: LocationProvider by lazy { FusedLocationProvider(context) }

    val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(context.userPreferencesDataStore)
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as WellnessApp).container
