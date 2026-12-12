package com.example.wellness_phone.monitor

enum class MonitoringStatus { NOT_SET_UP, OFF_NEEDS_ACCESS, READY }

fun monitoringStatus(onboardingDone: Boolean, hasUsageAccess: Boolean): MonitoringStatus = when {
    !onboardingDone -> MonitoringStatus.NOT_SET_UP
    !hasUsageAccess -> MonitoringStatus.OFF_NEEDS_ACCESS
    else -> MonitoringStatus.READY
}

/**
 * Starts the monitor when it is set up and allowed to run, e.g. after usage access is granted late.
 * Starting an already running service only re-posts its ongoing notification, so repeating this is safe.
 */
fun startMonitorWhenReady(status: MonitoringStatus, start: () -> Unit): Boolean {
    if (status != MonitoringStatus.READY) return false
    start()
    return true
}
