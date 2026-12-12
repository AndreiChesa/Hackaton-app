package com.example.wellness_phone.nudge

import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.FlagReason
import java.time.Duration

fun openAnywayCountdown(reason: FlagReason): Duration =
    if (reason == FlagReason.OPENED) DetectionThresholds.OPEN_ANYWAY_COUNTDOWN else DetectionThresholds.OPEN_ANYWAY_RISK_COUNTDOWN
