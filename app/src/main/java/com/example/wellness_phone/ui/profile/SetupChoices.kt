package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.detection.DetectionThresholds
import java.time.LocalTime

/** The chosen apps after a tap on [packageName]; null when the tap would leave none, as onboarding needs one. */
fun toggledApps(chosen: Set<String>, packageName: String): Set<String>? {
    val toggled = if (packageName in chosen) chosen - packageName else chosen + packageName
    return toggled.ifEmpty { null }
}

/** Rows for the tagged-apps table; an app no longer installed keeps the label it was saved with. */
fun taggedAppRows(chosen: Set<String>, installed: List<InstalledApp>, saved: List<TaggedAppEntity>): List<TaggedAppEntity> {
    val labels = saved.associate { it.packageName to it.label } + installed.associate { it.packageName to it.label }
    return chosen.map { TaggedAppEntity(it, labels[it] ?: it) }
}

// Only the wind-down time is stored; the bedtime the user picked is that time plus the fixed lead.
fun bedtimeFor(windDown: LocalTime): LocalTime = windDown.plus(DetectionThresholds.WIND_DOWN_LEAD)

/** The gray screen works through the Do Not Disturb rule or, on a test phone, the secure-settings grant. */
fun canGrayScreen(hasDndAccess: Boolean, canWriteSecureSettings: Boolean): Boolean = hasDndAccess || canWriteSecureSettings
