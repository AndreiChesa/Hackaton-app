package com.example.wellness_phone.phonedown

import java.time.Duration

fun sessionLength(chosen: Duration, demoMode: Boolean): Duration =
    if (demoMode) minOf(chosen, PhoneDownThresholds.DEMO_SESSION_LENGTH) else chosen
