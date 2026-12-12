package com.example.wellness_phone.ui.onboarding

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.core.net.toUri
import com.example.wellness_phone.monitor.hasUsageAccess

val LOCATION_PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

fun grantedPermissions(context: Context): Set<PermissionKind> =
    PermissionKind.entries.filter { isGranted(context, it) }.toSet()

private fun isGranted(context: Context, kind: PermissionKind): Boolean = when (kind) {
    PermissionKind.USAGE_ACCESS -> hasUsageAccess(context)
    PermissionKind.NOTIFICATIONS -> hasRuntimePermission(context, Manifest.permission.POST_NOTIFICATIONS)
    PermissionKind.OVERLAY -> Settings.canDrawOverlays(context)
    PermissionKind.DO_NOT_DISTURB ->
        context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    // "I'm here" needs a precise fix, so approximate location alone does not count.
    PermissionKind.LOCATION -> hasRuntimePermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    PermissionKind.BATTERY ->
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
}

private fun hasRuntimePermission(context: Context, permission: String): Boolean =
    context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

/**
 * Settings screen for the permissions that are not runtime dialogs; null for notifications and location.
 * Usage access names the app, so phones that support it open the app's own page, not the whole list. The overlay
 * request names it too, but Android 11 and later ignore that and always show the list.
 */
fun settingsIntentFor(context: Context, kind: PermissionKind): Intent? = when (kind) {
    PermissionKind.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, packageUri(context))
    PermissionKind.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri(context))
    PermissionKind.DO_NOT_DISTURB -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    PermissionKind.BATTERY -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri(context))
    PermissionKind.NOTIFICATIONS, PermissionKind.LOCATION -> null
}

fun appNotificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

fun appDetailsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(context))

// A phone without the app's own page opens the general list instead. Some phones lack the screen altogether;
// then the row simply stays off and can be skipped.
fun openSettingsScreen(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (missingScreen: ActivityNotFoundException) {
        if (intent.data != null) openSettingsScreen(context, Intent(intent.action))
    }
}

private fun packageUri(context: Context): Uri = "package:${context.packageName}".toUri()
