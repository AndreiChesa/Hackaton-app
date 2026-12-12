package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.detection.DetectionThresholds

object ProfileThresholds {
    // Minutes per hour at which a grid cell turns one shade darker. The risky-hour threshold is one of
    // the steps, so the two darkest shades are exactly the hours detection can flag.
    val HEAT_STEPS_MINUTES = listOf(1.0, 5.0, DetectionThresholds.MIN_RISKY_MINUTES, 30.0)
}
