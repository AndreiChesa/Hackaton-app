package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.R
import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.winddown.StillOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun windDownReachFollowsThePermissions() {
        assertEquals(WindDownReach.GRAY_AND_QUIET, windDownReach(hasDndAccess = true, canWriteSecureSettings = false))
        assertEquals(WindDownReach.GRAY_AND_QUIET, windDownReach(hasDndAccess = true, canWriteSecureSettings = true))
        assertEquals(WindDownReach.GRAY_ONLY, windDownReach(hasDndAccess = false, canWriteSecureSettings = true))
        assertEquals(WindDownReach.NOTHING, windDownReach(hasDndAccess = false, canWriteSecureSettings = false))
    }

    @Test
    fun windDownRuleLeftOnWithoutAccessIsToldAsQuietNow() {
        val reach = windDownReach(hasDndAccess = false, canWriteSecureSettings = true, stillOn = StillOn.WIND_DOWN_RULE)

        assertEquals(WindDownReach.ON_UNTIL_ACCESS, reach)
        assertNull(missingAccessNotice(reach, windDownOn = true, usualHoursGrayOn = true))
    }

    @Test
    fun grayOnlyNeverClaimsQuietNotifications() {
        assertEquals(R.string.profile_wind_down_text_gray_only, WindDownReach.GRAY_ONLY.description)
        assertEquals(R.string.profile_quiet_unavailable, missingAccessNotice(WindDownReach.GRAY_ONLY, windDownOn = true, usualHoursGrayOn = false))
    }

    @Test
    fun grayOnlyIsEnoughForTheUsualHours() {
        assertNull(missingAccessNotice(WindDownReach.GRAY_ONLY, windDownOn = false, usualHoursGrayOn = true))
    }

    @Test
    fun nothingWorkingAsksForAccessWhileASwitchIsOn() {
        assertEquals(R.string.profile_gray_unavailable, missingAccessNotice(WindDownReach.NOTHING, windDownOn = false, usualHoursGrayOn = true))
        assertNull(missingAccessNotice(WindDownReach.NOTHING, windDownOn = false, usualHoursGrayOn = false))
        assertNull(missingAccessNotice(WindDownReach.GRAY_AND_QUIET, windDownOn = true, usualHoursGrayOn = true))
    }
}
