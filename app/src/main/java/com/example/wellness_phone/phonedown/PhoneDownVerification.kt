package com.example.wellness_phone.phonedown

import com.example.wellness_phone.detection.UsageEvent
import com.example.wellness_phone.detection.UsageEventType
import java.time.Duration
import java.time.Instant

data class PhoneDownSession(val start: Instant, val length: Duration) {
    val lockDeadline: Instant get() = start.plus(PhoneDownThresholds.LOCK_GRACE)
}

enum class PhoneDownResult { IN_PROGRESS, CONFIRMED, NOT_CONFIRMED }

fun sessionLength(chosen: Duration, demoMode: Boolean): Duration =
    if (demoMode) minOf(chosen, PhoneDownThresholds.DEMO_SESSION_LENGTH) else chosen

/**
 * The phone-down time counts from the first lock after Start, not from the tap (decision on #14).
 * Screen events while the keyguard stays up are a glance at the lock screen and do not break the session.
 */
fun verifyPhoneDown(session: PhoneDownSession, events: List<UsageEvent>, now: Instant): PhoneDownResult {
    val fromFirstLock = events
        .filter { it.at >= session.start }
        .sortedBy { it.at }
        .dropWhile { it.type != UsageEventType.KEYGUARD_SHOWN }
    val lockedAt = fromFirstLock.firstOrNull()?.at ?: return waitingForLock(session, now)
    if (lockedAt > session.lockDeadline) return PhoneDownResult.NOT_CONFIRMED

    val endsAt = lockedAt.plus(session.length)
    val unlockedAt = fromFirstLock.drop(1).firstOrNull { it.type == UsageEventType.KEYGUARD_HIDDEN }?.at
    if (unlockedAt != null && unlockedAt < endsAt) return PhoneDownResult.NOT_CONFIRMED

    return if (now >= endsAt) PhoneDownResult.CONFIRMED else PhoneDownResult.IN_PROGRESS
}

private fun waitingForLock(session: PhoneDownSession, now: Instant): PhoneDownResult =
    if (now <= session.lockDeadline) PhoneDownResult.IN_PROGRESS else PhoneDownResult.NOT_CONFIRMED
