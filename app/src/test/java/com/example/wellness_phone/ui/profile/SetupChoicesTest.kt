package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.data.TaggedAppEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class SetupChoicesTest {

    @Test
    fun aTapAddsOrRemovesTheApp() {
        assertEquals(setOf("a", "b"), toggledApps(setOf("a"), "b"))
        assertEquals(setOf("a"), toggledApps(setOf("a", "b"), "b"))
    }

    @Test
    fun theLastChosenAppCannotBeRemoved() {
        assertNull(toggledApps(setOf("a"), "a"))
    }

    @Test
    fun rowsUseTheInstalledLabelAndKeepTheSavedOneForAMissingApp() {
        val rows = taggedAppRows(
            chosen = setOf("video", "gone", "unknown"),
            installed = listOf(InstalledApp("video", "Video")),
            saved = listOf(TaggedAppEntity("gone", "Old app"), TaggedAppEntity("video", "Old video name")),
        )

        assertEquals(
            setOf(TaggedAppEntity("video", "Video"), TaggedAppEntity("gone", "Old app"), TaggedAppEntity("unknown", "unknown")),
            rows.toSet(),
        )
    }

    @Test
    fun bedtimeIsOneHourAfterWindDown() {
        assertEquals(LocalTime.of(23, 30), bedtimeFor(LocalTime.of(22, 30)))
        assertEquals(LocalTime.of(0, 15), bedtimeFor(LocalTime.of(23, 15)))
    }

    @Test
    fun grayScreenNeedsDoNotDisturbAccessOrTheSecureSettingsGrant() {
        assertFalse(canGrayScreen(hasDndAccess = false, canWriteSecureSettings = false))
        assertTrue(canGrayScreen(hasDndAccess = true, canWriteSecureSettings = false))
        assertTrue(canGrayScreen(hasDndAccess = false, canWriteSecureSettings = true))
    }
}
