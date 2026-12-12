package com.example.wellness_phone.detection

import java.time.Instant

enum class UsageEventType { APP_FOREGROUND, APP_BACKGROUND, SCREEN_ON, SCREEN_OFF, KEYGUARD_SHOWN, KEYGUARD_HIDDEN }

data class UsageEvent(val at: Instant, val type: UsageEventType, val packageName: String?)
