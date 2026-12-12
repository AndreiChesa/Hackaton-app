package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.data.SettingsEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class FeatureSwitchesTest {

    private val allOff = SettingsEntity(
        installId = "test",
        headsUpEnabled = false,
        nudgesEnabled = false,
        windDownEnabled = false,
        riskyGrayscaleEnabled = false,
        streakEnabled = false,
    )

    @Test
    fun eachSwitchReadsItsOwnSetting() {
        assertEquals(setOf(Feature.HEADS_UP), switchesOn(allOff.copy(headsUpEnabled = true)))
        assertEquals(setOf(Feature.PAUSE_SCREEN), switchesOn(allOff.copy(nudgesEnabled = true)))
        assertEquals(setOf(Feature.WIND_DOWN), switchesOn(allOff.copy(windDownEnabled = true)))
        assertEquals(setOf(Feature.RISKY_GRAYSCALE), switchesOn(allOff.copy(riskyGrayscaleEnabled = true)))
        assertEquals(setOf(Feature.STREAK), switchesOn(allOff.copy(streakEnabled = true)))
    }

    @Test
    fun newInstallHasEveryFeatureOnExceptTheOptInHeadsUp() {
        val expected = setOf(Feature.PAUSE_SCREEN, Feature.WIND_DOWN, Feature.RISKY_GRAYSCALE, Feature.STREAK)

        assertEquals(expected, switchesOn(SettingsEntity(installId = "test")))
    }

    private fun switchesOn(settings: SettingsEntity): Set<Feature> =
        Feature.entries.filter { settings.isOn(it) }.toSet()
}
