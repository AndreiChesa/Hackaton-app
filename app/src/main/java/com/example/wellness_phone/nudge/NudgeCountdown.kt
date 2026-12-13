package com.example.wellness_phone.nudge

private const val MILLIS_PER_SECOND = 1_000L

/** Whole seconds left until [endMillis], rounded up so the label reaches 0 only when the wait is over. */
fun secondsUntil(endMillis: Long, nowMillis: Long): Int {
    val left = endMillis - nowMillis
    if (left <= 0) return 0
    return ((left + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt()
}
