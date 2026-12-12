package com.example.wellness_phone.monitor

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import androidx.core.content.ContextCompat

// Screen and keyguard usage events exist from Android 9 (API 28); below that the monitor does not run.
private const val MONITOR_MIN_SDK = Build.VERSION_CODES.P

object MonitorStarter {

    // A3 (onboarding, #5) adds "onboarding finished" to this check so the monitor never starts before setup.
    fun canStart(context: Context): Boolean =
        Build.VERSION.SDK_INT >= MONITOR_MIN_SDK && hasUsageAccess(context)

    /** Starts the monitor if it can run; returns false otherwise. Call from a foreground activity or a boot broadcast. */
    fun startIfReady(context: Context): Boolean {
        if (!canStart(context)) return false
        ContextCompat.startForegroundService(context, Intent(context, UsageMonitorService::class.java))
        return true
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, UsageMonitorService::class.java))
    }
}

fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(AppOpsManager::class.java)
    val operation = AppOpsManager.OPSTR_GET_USAGE_STATS
    val uid = Process.myUid()
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(operation, uid, context.packageName)
    } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(operation, uid, context.packageName)
    }
    return mode == AppOpsManager.MODE_ALLOWED
}
