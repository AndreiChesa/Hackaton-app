package com.example.wellness_phone.data

import org.junit.Assert.assertEquals
import org.junit.Test

class InstalledAppsTest {

    @Test
    fun excludesThisAppDropsDuplicatesAndSortsByLabel() {
        val apps = listOf(
            InstalledApp("com.video", "video"),
            InstalledApp("com.example.wellness_phone", "Foreground"),
            InstalledApp("com.chat", "Chat"),
            InstalledApp("com.chat", "Chat"),
            InstalledApp("com.alarm", "Alarm"),
        )

        val offered = launcherAppsToOffer(apps, ownPackage = "com.example.wellness_phone")

        assertEquals(listOf("com.alarm", "com.chat", "com.video"), offered.map { it.packageName })
    }
}
