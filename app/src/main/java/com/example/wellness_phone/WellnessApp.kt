package com.example.wellness_phone

import android.app.Application

class WellnessApp : Application() {
    val container = AppContainer(this)

    override fun onCreate() {
        super.onCreate()
        container.purgeOldDataInBackground()
        container.forgetWindDownEndsAheadInBackground()
    }
}
