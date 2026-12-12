package com.example.wellness_phone.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.example.wellness_phone.nudge.DEFAULT_TAGGED_APP_NAMES

data class InstalledApp(val packageName: String, val label: String)

// Only apps with a launcher icon; the manifest declares this query, so no QUERY_ALL_PACKAGES is needed.
fun installedLauncherApps(context: Context): List<InstalledApp> {
    val packageManager = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = packageManager.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
    return launcherAppsToOffer(apps, context.packageName)
}

// The well-known apps (TikTok, Instagram, YouTube and the like) come first and are always offered, so they
// can be picked before they are installed; the rest follow by name.
fun launcherAppsToOffer(apps: List<InstalledApp>, ownPackage: String): List<InstalledApp> {
    val known = DEFAULT_TAGGED_APP_NAMES.map { (packageName, label) -> InstalledApp(packageName, label) }
    val others = apps.filter { it.packageName != ownPackage && it.packageName !in DEFAULT_TAGGED_APP_NAMES }
        .distinctBy { it.packageName }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    return known + others
}
