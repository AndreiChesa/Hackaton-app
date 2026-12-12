package com.example.wellness_phone.phonedown

import java.time.Duration

object PhoneDownThresholds {
    val DEMO_SESSION_LENGTH: Duration = Duration.ofSeconds(15)

    // Start is tapped on an unlocked phone, so the user gets this long to lock it (decision on #14).
    val LOCK_GRACE: Duration = Duration.ofSeconds(30)
}
