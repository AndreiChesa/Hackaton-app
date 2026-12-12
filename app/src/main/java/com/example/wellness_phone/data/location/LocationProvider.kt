package com.example.wellness_phone.data.location

import com.example.wellness_phone.data.model.GeoPoint
import kotlinx.coroutines.flow.Flow

/**
 * Sursa de poziții GPS. Interfața permite testarea ViewModel-ului fără Play Services.
 *
 * Flow-ul se termină cu excepție dacă locația nu poate fi obținută (ex: fără permisiune).
 */
interface LocationProvider {
    fun locationUpdates(): Flow<GeoPoint>
}
