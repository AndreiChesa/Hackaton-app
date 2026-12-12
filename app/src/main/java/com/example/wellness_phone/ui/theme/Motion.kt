package com.example.wellness_phone.ui.theme

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private const val ANIMATIONS_OFF_SCALE = 0f
private const val DEFAULT_ANIMATOR_SCALE = 1f

// "Remove animations" in the accessibility settings sets the animator scale to 0; endless motion then stays still.
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, DEFAULT_ANIMATOR_SCALE) == ANIMATIONS_OFF_SCALE
    }
}
