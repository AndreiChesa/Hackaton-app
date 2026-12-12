package com.example.wellness_phone.spike

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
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
private const val EVENT_ACTIVITY_PAUSED = 2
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
    val lastSeenByPackage = linkedMapOf<String, Long>()
    while (events.hasNextEvent()) {
        events.getNextEvent(event)
        val name = usageEventNames[event.eventType] ?: "type ${event.eventType}"
        countsByName.merge(name, 1, Int::plus)
        if (event.eventType == EVENT_ACTIVITY_RESUMED || event.eventType == EVENT_ACTIVITY_PAUSED) {
            lastSeenByPackage[event.packageName] = event.timeStamp
        }
    }
    if (countsByName.isEmpty()) return "No events in the last 60 s. Open another app, lock and unlock, then query again."
    val otherPackages = lastSeenByPackage.keys.filter { it != context.packageName }
    val verdict = if (otherPackages.isEmpty()) {
        "FAIL: only this app seen. Open another app first and finish the whole sequence within 60 s."
    } else {
        "PASS: another app is visible (${otherPackages.joinToString()})"
    }
    val screenEventsNote =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) "\n(API below 28: no screen or keyguard events)" else ""
    return "$verdict\nPackages seen (resumed or paused):\n" +
        lastSeenByPackage.entries.joinToString("\n") { "${it.key} at ${SpikeLog.clockTime(it.value)}" } + "\n" +
        countsByName.entries.joinToString("\n") { "${it.key}: ${it.value}" } + screenEventsNote
}

fun canUseFullScreenIntent(context: Context): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent().toString()
    } else {
        "n/a below API 34"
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
