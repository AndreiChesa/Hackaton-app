package com.example.wellness_phone

import android.content.Context
import com.example.wellness_phone.time.MovableClock
import java.time.Clock
import java.time.ZoneId

private val APP_ZONE: ZoneId = ZoneId.of("Europe/Bucharest")

class AppContainer {
    // Demo mode sets movableClock.offset; everything else just reads clock.
    val movableClock = MovableClock(Clock.system(APP_ZONE))
    val clock: Clock = movableClock
}

val Context.appContainer: AppContainer
    get() = (applicationContext as WellnessApp).container
