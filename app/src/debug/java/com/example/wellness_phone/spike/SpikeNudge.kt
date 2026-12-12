package com.example.wellness_phone.spike

import android.content.Context
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.detection.RiskFlag
import com.example.wellness_phone.nudge.Nudge
import com.example.wellness_phone.nudge.NudgeLauncher
import com.example.wellness_phone.nudge.appDisplayName
import com.example.wellness_phone.nudge.longSessionText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TEST_NUDGE_DELAY_MS = 10_000L
private const val TEST_SESSION_MINUTES = 24L

// Demo shortcut: skips detection and fires a long-session nudge for whatever app is in front after the delay.
fun fireTestNudgeSoon(context: Context) {
    val appContext = context.applicationContext
    val container = appContext.appContainer
    container.appScope.launch {
        delay(TEST_NUDGE_DELAY_MS)
        val packageName = container.currentForegroundPackage.value ?: return@launch
        val flag = RiskFlag(packageName, container.clock.instant(), FlagReason.LONG_SESSION)
        val id = container.nudgeRepository.record(flag)
        val reason = longSessionText(appContext.resources, appDisplayName(appContext, packageName), TEST_SESSION_MINUTES)
        NudgeLauncher.show(appContext, Nudge(id, packageName, flag.reason, reason))
    }
}
