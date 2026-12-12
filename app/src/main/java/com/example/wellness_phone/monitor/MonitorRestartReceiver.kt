package com.example.wellness_phone.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Boot and app update both kill the service; these two broadcasts are allowed to start a foreground service.
private val RESTART_ACTIONS = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)

class MonitorRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in RESTART_ACTIONS) return
        MonitorStarter.startIfReady(context)
    }
}
