package com.example.wellness_phone.spike

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings

private const val QUERY_WINDOW_MS = 60_000L
private const val EXIT_REASONS_SHOWN = 5

// Raw ids: several constants are newer than minSdk, and ids that the OS never reports simply do not show up.
private const val EVENT_ACTIVITY_RESUMED = 1
private val usageEventNames = mapOf(
    1 to "ACTIVITY_RESUMED",
    2 to "ACTIVITY_PAUSED",
    15 to "SCREEN_INTERACTIVE",
    16 to "SCREEN_NON_INTERACTIVE",
    17 to "KEYGUARD_SHOWN",
    18 to "KEYGUARD_HIDDEN",
)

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

fun queryLastMinute(context: Context): String {
    if (!hasUsageAccess(context)) return "Usage access is not granted."
    val usageStats = context.getSystemService(UsageStatsManager::class.java)
    val now = System.currentTimeMillis()
    val events = usageStats.queryEvents(now - QUERY_WINDOW_MS, now)
    val event = UsageEvents.Event()
    val countsByName = mutableMapOf<String, Int>()
    var latestForegroundPackage: String? = null
    while (events.hasNextEvent()) {
        events.getNextEvent(event)
        val name = usageEventNames[event.eventType] ?: "type ${event.eventType}"
        countsByName.merge(name, 1, Int::plus)
        if (event.eventType == EVENT_ACTIVITY_RESUMED) latestForegroundPackage = event.packageName
    }
    if (countsByName.isEmpty()) return "No events in the last 60 s. Switch apps, lock and unlock, then query again."
    val screenEventsNote =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) "\n(API below 28: no screen or keyguard events)" else ""
    return "Latest foreground: $latestForegroundPackage\n" +
        countsByName.entries.joinToString("\n") { "${it.key}: ${it.value}" } + screenEventsNote
}

fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

fun isIgnoringBatteryOptimizations(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

fun recentExitReasons(context: Context): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return "Exit reasons need API 30."
    val activityManager = context.getSystemService(ActivityManager::class.java)
    val exits = activityManager.getHistoricalProcessExitReasons(null, 0, EXIT_REASONS_SHOWN)
    if (exits.isEmpty()) return "No recorded process exits."
    return exits.joinToString("\n") {
        "${SpikeLog.clockTime(it.timestamp)} reason=${it.reason} ${it.description.orEmpty()}"
    }
}
