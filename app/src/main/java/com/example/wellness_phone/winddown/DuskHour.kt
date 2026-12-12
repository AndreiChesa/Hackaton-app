package com.example.wellness_phone.winddown

import com.example.wellness_phone.AppContainer
import com.example.wellness_phone.detection.DetectionThresholds.DUSK_HOUR_LEAD
import com.example.wellness_phone.detection.windDownSince
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** True in the hour before tonight's wind-down starts; false once it has started. */
fun isDuskHour(now: Instant, windDown: LocalTime, zone: ZoneId): Boolean {
    if (windDownSince(now, windDown, zone) != null) return false
    return windDownSince(now.plus(DUSK_HOUR_LEAD), windDown, zone) != null
}

/** Tonight's wind-down time while the dusk hour runs, or null outside it or when wind-down is switched off. */
suspend fun duskHourWindDownOrNull(container: AppContainer): LocalTime? {
    if (!container.settingsRepository.settings().windDownEnabled) return null
    val windDown = container.nudgeSettings.current().windDown
    val clock = container.clock
    return windDown.takeIf { isDuskHour(clock.instant(), it, clock.zone) }
}
