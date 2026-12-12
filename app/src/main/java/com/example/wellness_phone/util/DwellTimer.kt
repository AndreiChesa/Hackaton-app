package com.example.wellness_phone.util

import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import java.util.Locale

/** Cât trebuie să stea utilizatorul în sală. DEMO e pentru prezentări live. */
enum class DwellMode(val requiredMillis: Long) {
    REAL(15 * 60 * 1_000L),
    DEMO(10 * 1_000L),
}

/** Prezența în curs la o sală: din momentul [startedAtMillis] utilizatorul e continuu în rază. */
data class DwellSession(
    val questId: String,
    val startedAtMillis: Long,
) {
    fun elapsedMillis(nowMillis: Long): Long = (nowMillis - startedAtMillis).coerceAtLeast(0)

    fun isComplete(nowMillis: Long, mode: DwellMode): Boolean = elapsedMillis(nowMillis) >= mode.requiredMillis
}

/**
 * Cea mai apropiată sală necompletată aflată la cel mult [radiusMeters] de [location], sau `null`.
 * [excludedIds]: săli care nu trebuie să pornească un cronometru (ex: completare în curs de salvare).
 */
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

/**
 * Următoarea stare a cronometrului:
 * - intrare în raza unei săli → sesiune nouă, pornită acum;
 * - tot în raza aceleiași săli → aceeași sesiune (timpul continuă);
 * - ieșire din rază → `null` (cronometrul se oprește și se resetează);
 * - trecere direct în raza altei săli → sesiune nouă pentru noua sală.
 */
fun nextDwellSession(current: DwellSession?, questInRadius: Quest?, nowMillis: Long): DwellSession? = when {
    questInRadius == null -> null
    current?.questId == questInRadius.id -> current
    else -> DwellSession(questInRadius.id, nowMillis)
}

/** Progresul între 0 și 1. */
fun dwellFraction(elapsedMillis: Long, requiredMillis: Long): Float =
    if (requiredMillis <= 0) 1f else (elapsedMillis.toFloat() / requiredMillis).coerceIn(0f, 1f)

/** Ex: 65 000 → „01:05”, 900 000 → „15:00”. */
fun formatElapsed(millis: Long): String {
    val totalSeconds = millis.coerceAtLeast(0) / 1_000
    return String.format(Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}

/** Ex: 900 000 → „15 minute”, 10 000 → „10 secunde”, 60 000 → „1 minut”. */
fun formatDurationWords(millis: Long): String {
    val seconds = millis.coerceAtLeast(0) / 1_000
    return when {
        seconds >= 60 && seconds % 60 == 0L -> (seconds / 60).let { if (it == 1L) "1 minut" else "$it minute" }
        seconds == 1L -> "1 secundă"
        else -> "$seconds secunde"
    }
}
