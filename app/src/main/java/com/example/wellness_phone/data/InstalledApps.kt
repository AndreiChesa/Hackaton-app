package com.example.wellness_phone.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class InstalledApp(val packageName: String, val label: String)

// Only apps with a launcher icon; the manifest declares this query, so no QUERY_ALL_PACKAGES is needed.
fun installedLauncherApps(context: Context): List<InstalledApp> {
    val packageManager = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = packageManager.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
    return launcherAppsToOffer(apps, context.packageName)
}

fun launcherAppsToOffer(apps: List<InstalledApp>, ownPackage: String): List<InstalledApp> =
    apps.filter { it.packageName != ownPackage }
        .distinctBy { it.packageName }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
