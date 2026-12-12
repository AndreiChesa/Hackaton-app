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
        placesEnabled = false,
    )

    @Test
    fun eachSwitchReadsItsOwnSetting() {
        assertEquals(setOf(Feature.HEADS_UP), switchesOn(allOff.copy(headsUpEnabled = true)))
        assertEquals(setOf(Feature.PAUSE_SCREEN), switchesOn(allOff.copy(nudgesEnabled = true)))
        assertEquals(setOf(Feature.WIND_DOWN), switchesOn(allOff.copy(windDownEnabled = true)))
        assertEquals(setOf(Feature.RISKY_GRAYSCALE), switchesOn(allOff.copy(riskyGrayscaleEnabled = true)))
        assertEquals(setOf(Feature.STREAK), switchesOn(allOff.copy(streakEnabled = true)))
        assertEquals(setOf(Feature.PLACES), switchesOn(allOff.copy(placesEnabled = true)))
    }

    @Test
    fun newInstallHasEveryFeatureOnExceptTheOptInHeadsUp() {
        val expected = setOf(Feature.PAUSE_SCREEN, Feature.WIND_DOWN, Feature.RISKY_GRAYSCALE, Feature.STREAK, Feature.PLACES)

        assertEquals(expected, switchesOn(SettingsEntity(installId = "test")))
    }

    @Test
    fun turningASwitchOnChangesOnlyItsOwnSetting() {
        Feature.entries.forEach { feature ->
            assertEquals(setOf(feature), switchesOn(allOff.withFeature(feature, on = true)))
        }
    }

    @Test
    fun turningASwitchOffLeavesTheOthersOn() {
        val allOn = Feature.entries.fold(allOff) { settings, feature -> settings.withFeature(feature, on = true) }

        assertEquals(Feature.entries.toSet() - Feature.STREAK, switchesOn(allOn.withFeature(Feature.STREAK, on = false)))
    }

    private fun switchesOn(settings: SettingsEntity): Set<Feature> =
        Feature.entries.filter { settings.isOn(it) }.toSet()
}
