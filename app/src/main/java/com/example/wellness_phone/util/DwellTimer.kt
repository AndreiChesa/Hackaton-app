package com.example.wellness_phone.util

import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import java.util.Locale

/** Debug-only dwell durations. */
enum class DwellMode(val requiredMillis: Long, val labelPrefix: String) {
    REAL(15 * 60 * 1_000L, "Real"),
    DEMO(10 * 1_000L, "Demo");

    val shortDuration: String
        get() {
            val seconds = requiredMillis / 1_000
            return if (seconds >= 60 && seconds % 60 == 0L) "${seconds / 60}m" else "${seconds}s"
        }

    val chipLabel: String
        get() = "$labelPrefix: $shortDuration"
}

/** Active debug dwell session for a single quest. */
data class DwellSession(
    val questId: String,
    val startedAtMillis: Long,
) {
    fun elapsedMillis(nowMillis: Long): Long = (nowMillis - startedAtMillis).coerceAtLeast(0)

    fun isComplete(nowMillis: Long, mode: DwellMode): Boolean = elapsedMillis(nowMillis) >= mode.requiredMillis
}

/** Nearest incomplete quest within [radiusMeters] of [location], or `null`. */
fun findQuestInRadius(
    location: GeoPoint?,
    quests: List<Quest>,
    radiusMeters: Double = DEFAULT_QUEST_RADIUS_METERS,
    excludedIds: Set<String> = emptySet(),
): Quest? {
    if (location == null || !isValidCoordinate(location.latitude, location.longitude)) return null
    return quests
        .asSequence()
        .filter { !it.isCompleted && it.id !in excludedIds && isValidCoordinate(it.latitude, it.longitude) }
        .map { it to distanceInMeters(location.latitude, location.longitude, it.latitude, it.longitude) }
        .filter { (_, distance) -> distance <= radiusMeters }
        .minByOrNull { (_, distance) -> distance }
        ?.first
}

/** Computes the next dwell session when entering, staying in, leaving, or switching a pin's radius. */
fun nextDwellSession(current: DwellSession?, questInRadius: Quest?, nowMillis: Long): DwellSession? = when {
    questInRadius == null -> null
    current?.questId == questInRadius.id -> current
    else -> DwellSession(questInRadius.id, nowMillis)
}

fun dwellFraction(elapsedMillis: Long, requiredMillis: Long): Float =
    if (requiredMillis <= 0) 1f else (elapsedMillis.toFloat() / requiredMillis).coerceIn(0f, 1f)

/** Formats elapsed millis as `MM:SS`. */
fun formatElapsed(millis: Long): String {
    val totalSeconds = millis.coerceAtLeast(0) / 1_000
    return String.format(Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}

/** Formats duration in English words, e.g. `15 minutes`, `10 seconds`, `1 minute`. */
fun formatDurationWords(millis: Long): String {
    val seconds = millis.coerceAtLeast(0) / 1_000
    return when {
        seconds >= 60 && seconds % 60 == 0L -> (seconds / 60).let { if (it == 1L) "1 minute" else "$it minutes" }
        seconds == 1L -> "1 second"
        else -> "$seconds seconds"
    }
}
