package com.example.wellness_phone.ui.profile

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

// Declared only by the debug build's manifest, so main code never names a debug class.
const val DEMO_CONTROLS_ACTION = "com.example.wellness_phone.DEMO_CONTROLS"

/** The intent for the demo controls page, or null where no activity answers it (release builds). */
fun demoControlsIntent(packageName: String, resolves: (Intent) -> Boolean): Intent? {
    val intent = Intent(DEMO_CONTROLS_ACTION).setPackage(packageName)
    return intent.takeIf(resolves)
}

fun demoControlsIntent(context: Context): Intent? = demoControlsIntent(context.packageName) {
    context.packageManager.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY) != null
}
