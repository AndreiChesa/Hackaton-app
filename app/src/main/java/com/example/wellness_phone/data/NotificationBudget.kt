package com.example.wellness_phone.data

import com.example.wellness_phone.detection.usageDayStart
import java.time.Clock

enum class NotificationKind { HEADS_UP, HEADS_UP_SILENCED }

const val MAX_NOTIFICATIONS_PER_DAY = 3

/** The one place that counts app notifications per usage day. Other features call [canShow] and [recordShown]. */
class NotificationBudget(private val dao: NotificationLogDao, private val clock: Clock) {

    suspend fun canShow(): Boolean = shownToday() < MAX_NOTIFICATIONS_PER_DAY

    suspend fun shownToday(): Int =
        dao.countShownSince(usageDayStart(clock.instant(), clock.zone).toEpochMilli(), NotificationKind.HEADS_UP_SILENCED.name)

    suspend fun shownToday(kind: NotificationKind): Int =
        dao.countOfKindSince(kind.name, usageDayStart(clock.instant(), clock.zone).toEpochMilli())

    suspend fun recordShown(kind: NotificationKind, windowStartMillis: Long? = null) =
        dao.insert(NotificationLogEntity(kind = kind.name, atMillis = clock.millis(), windowStartMillis = windowStartMillis))

    // "Not now": not a shown notification, so it does not use up the cap.
    suspend fun recordSilenced(windowStartMillis: Long) = recordShown(NotificationKind.HEADS_UP_SILENCED, windowStartMillis)

    /** Window starts that already got a heads-up or were silenced; recent ones only, as windows repeat weekly. */
    suspend fun handledWindowStarts(): Set<Long> {
        val from = clock.instant().minusSeconds(HANDLED_LOOKBACK_SECONDS).toEpochMilli()
        return (dao.windowStartsOfKind(NotificationKind.HEADS_UP.name, from) +
            dao.windowStartsOfKind(NotificationKind.HEADS_UP_SILENCED.name, from)).toSet()
    }
}

private const val HANDLED_LOOKBACK_SECONDS = 2L * 24 * 3600
