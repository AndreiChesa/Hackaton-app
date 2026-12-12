package com.example.wellness_phone.monitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonitoringStatusTest {
    @Test
    fun `not set up while onboarding is not done, whatever the access`() {
        assertEquals(MonitoringStatus.NOT_SET_UP, monitoringStatus(onboardingDone = false, hasUsageAccess = false))
        assertEquals(MonitoringStatus.NOT_SET_UP, monitoringStatus(onboardingDone = false, hasUsageAccess = true))
    }

    @Test
    fun `off when onboarding is done but usage access is missing`() {
        assertEquals(MonitoringStatus.OFF_NEEDS_ACCESS, monitoringStatus(onboardingDone = true, hasUsageAccess = false))
    }

    @Test
    fun `ready when onboarding is done and usage access is granted`() {
        assertEquals(MonitoringStatus.READY, monitoringStatus(onboardingDone = true, hasUsageAccess = true))
    }

    @Test
    fun `resume after a late grant starts the monitor`() {
        var starts = 0
        val started = startMonitorWhenReady(monitoringStatus(onboardingDone = true, hasUsageAccess = true)) { starts++ }
        assertTrue(started)
        assertEquals(1, starts)
    }

    @Test
    fun `resume without access or before onboarding does not start the monitor`() {
        var starts = 0
        assertFalse(startMonitorWhenReady(monitoringStatus(onboardingDone = true, hasUsageAccess = false)) { starts++ })
        assertFalse(startMonitorWhenReady(monitoringStatus(onboardingDone = false, hasUsageAccess = true)) { starts++ })
        assertEquals(0, starts)
    }
}