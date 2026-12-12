package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.distanceInMeters
import com.example.wellness_phone.util.dwellFraction
import com.example.wellness_phone.util.formatElapsed
import com.example.wellness_phone.util.isWithinQuestRadius

enum class LocationPermissionStatus { NOT_REQUESTED, GRANTED, DENIED }

/** Statusul unui task. IN_PROGRESS = cronometrul de prezență rulează pentru sala respectivă. */
enum class QuestStatus { ACTIVE, IN_PROGRESS, COMPLETED }

/** Un rând din tab-ul Task-uri. [dwellElapsedMillis] e setat doar pentru task-ul în curs. */
data class TaskItem(
    val quest: Quest,
    val status: QuestStatus,
    val distanceMeters: Double?,
    val dwellElapsedMillis: Long? = null,
)

/** Cerere unică de mutare a camerei. [token] diferă la fiecare cerere, chiar pentru același loc. */
data class CameraFocus(
    val target: GeoPoint,
    val token: Long,
)

/** Cronometrul de prezență afișat în UI (banner, bottom sheet, Task-uri). */
data class DwellProgress(
    val questId: String,
    val elapsedMillis: Long,
    val requiredMillis: Long,
) {
    val fraction: Float get() = dwellFraction(elapsedMillis, requiredMillis)
    val elapsedLabel: String get() = formatElapsed(elapsedMillis)
    val requiredLabel: String get() = formatElapsed(requiredMillis)
}

data class MapUiState(
    val quests: List<Quest> = emptyList(),
    val questSource: QuestSource? = null,
    val selectedQuestId: String? = null,
    val userLocation: GeoPoint? = null,
    val locationPermission: LocationPermissionStatus = LocationPermissionStatus.NOT_REQUESTED,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val cameraFocus: CameraFocus? = null,
    val dwellMode: DwellMode = DwellMode.REAL,
    val dwell: DwellProgress? = null,
    /** Mesaj de afișat o singură dată (snackbar); UI-ul confirmă cu `onMessageShown()`. */
    val message: String? = null,
) {
    val selectedQuest: Quest?
        get() = selectedQuestId?.let(::questById)

    /** Sala la care rulează acum cronometrul. */
    val dwellQuest: Quest?
        get() = dwell?.questId?.let(::questById)

    /** Distanța până la quest-ul selectat, sau `null` dacă nu știm unde e utilizatorul. */
    val distanceToSelectedMeters: Double?
        get() = selectedQuest?.let(::distanceTo)

    val isUserAtSelectedQuest: Boolean
        get() = selectedQuest?.let(::isUserAt) ?: false

    /** Cronometrul, doar dacă rulează pentru quest-ul selectat. */
    val selectedDwell: DwellProgress?
        get() = dwell?.takeIf { it.questId == selectedQuestId }

    val completedCount: Int
        get() = quests.count { it.isCompleted }

    /** Lista pentru tab-ul Task-uri: întâi cel în curs, apoi cele active (cele mai apropiate primele), apoi cele completate. */
    val tasks: List<TaskItem>
        get() = quests
            .map { quest ->
                val status = statusOf(quest)
                TaskItem(
                    quest = quest,
                    status = status,
                    distanceMeters = distanceTo(quest),
                    dwellElapsedMillis = dwell?.elapsedMillis?.takeIf { status == QuestStatus.IN_PROGRESS },
                )
            }
            .sortedWith(compareBy<TaskItem> { it.status.sortOrder }.thenBy { it.distanceMeters ?: Double.MAX_VALUE })

    fun statusOf(quest: Quest): QuestStatus = when {
        quest.isCompleted -> QuestStatus.COMPLETED
        dwell?.questId == quest.id -> QuestStatus.IN_PROGRESS
        else -> QuestStatus.ACTIVE
    }

    private fun questById(id: String): Quest? = quests.firstOrNull { it.id == id }

    private fun distanceTo(quest: Quest): Double? {
        val user = userLocation ?: return null
        return distanceInMeters(user.latitude, user.longitude, quest.latitude, quest.longitude)
    }

    private fun isUserAt(quest: Quest): Boolean {
        val user = userLocation ?: return false
        return isWithinQuestRadius(user.latitude, user.longitude, quest.latitude, quest.longitude)
    }

    private val QuestStatus.sortOrder: Int
        get() = when (this) {
            QuestStatus.IN_PROGRESS -> 0
            QuestStatus.ACTIVE -> 1
            QuestStatus.COMPLETED -> 2
        }
}
