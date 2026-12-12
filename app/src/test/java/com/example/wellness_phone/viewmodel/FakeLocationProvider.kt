package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.location.LocationProvider
import com.example.wellness_phone.data.model.GeoPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** LocationProvider controlat din teste: `send(...)` emite o poziție, `failWith` simulează o eroare GPS. */
class FakeLocationProvider : LocationProvider {

    private val updates = MutableSharedFlow<GeoPoint>(extraBufferCapacity = 16)
    var failWith: Throwable? = null

    /** Câți colectori ascultă acum (0 = GPS oprit). */
    val activeCollectors: Int get() = updates.subscriptionCount.value

    fun send(point: GeoPoint) {
        check(updates.tryEmit(point))
    }

    override fun locationUpdates(): Flow<GeoPoint> = flow {
        failWith?.let { throw it }
        emitAll(updates)
    }
}
