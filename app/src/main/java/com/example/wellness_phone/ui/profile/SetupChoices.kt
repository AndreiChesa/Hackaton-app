package com.example.wellness_phone.ui.profile

import androidx.annotation.StringRes
import com.example.wellness_phone.R
import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.data.TaggedAppEntity
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.winddown.StillOn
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

/** What wind-down really does on this phone, said in one line under its switch. */
enum class WindDownReach(@get:StringRes val description: Int) {
    GRAY_AND_QUIET(R.string.profile_wind_down_text),
    ON_UNTIL_ACCESS(R.string.profile_wind_down_text_on_until_access),
    GRAY_ONLY(R.string.profile_wind_down_text_gray_only),
    NOTHING(R.string.profile_wind_down_text_nothing),
}

// The Do Not Disturb rule quiets notifications and grays the screen through its device effect (Android 15+, the
// minimum here); without it, only the secure-settings grant of a test phone can gray the screen.
// The wind-down rule left on without access still quiets the phone, whatever the access says.
fun windDownReach(hasDndAccess: Boolean, canWriteSecureSettings: Boolean, stillOn: StillOn? = null): WindDownReach = when {
    stillOn == StillOn.WIND_DOWN_RULE -> WindDownReach.ON_UNTIL_ACCESS
    hasDndAccess -> WindDownReach.GRAY_AND_QUIET
    canWriteSecureSettings -> WindDownReach.GRAY_ONLY
    else -> WindDownReach.NOTHING
}

/** The notice under the wind-down switches when a switched-on feature can't fully work here; null when it can. */
@StringRes
fun missingAccessNotice(reach: WindDownReach, windDownOn: Boolean, usualHoursGrayOn: Boolean): Int? = when {
    reach == WindDownReach.NOTHING && (windDownOn || usualHoursGrayOn) -> R.string.profile_gray_unavailable
    reach == WindDownReach.GRAY_ONLY && windDownOn -> R.string.profile_quiet_unavailable
    else -> null
}
