package com.example.wellness_phone.data

import com.example.wellness_phone.nudge.DEFAULT_TAGGED_APP_NAMES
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

        val known = DEFAULT_TAGGED_APP_NAMES.keys.toList()
        assertEquals(known + listOf("com.alarm", "com.chat", "com.video"), offered.map { it.packageName })
    }

    @Test
    fun wellKnownAppsAreOfferedFirstAndOnlyOnceEvenWhenInstalled() {
        val apps = listOf(InstalledApp("com.instagram.android", "Instagram"), InstalledApp("com.alarm", "Alarm"))

        val offered = launcherAppsToOffer(apps, ownPackage = "com.example.wellness_phone")

        assertEquals(listOf("TikTok", "Instagram"), offered.take(2).map { it.label })
        assertEquals(1, offered.count { it.packageName == "com.instagram.android" })
        assertEquals("com.alarm", offered.last().packageName)
    }
}
