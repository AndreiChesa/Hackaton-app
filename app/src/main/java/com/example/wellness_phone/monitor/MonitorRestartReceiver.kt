package com.example.wellness_phone.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.wellness_phone.appContainer
import kotlinx.coroutines.launch

// Boot and app update both kill the service; these two broadcasts are allowed to start a foreground service.
private val RESTART_ACTIONS = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)

class MonitorRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in RESTART_ACTIONS) return
        val container = context.appContainer
        // Reading the settings row is a database call, so it runs off the main thread while the broadcast stays alive.
        val pendingResult = goAsync()
        container.appScope.launch {
            try {
                MonitorStarter.startIfReady(context, container.settingsRepository.settings().onboardingDone)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
