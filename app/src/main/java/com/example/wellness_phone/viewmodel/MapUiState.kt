package com.example.wellness_phone.viewmodel

import com.example.wellness_phone.data.TaskPlace
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.model.QuestSource
import com.example.wellness_phone.util.DwellMode
import com.example.wellness_phone.util.distanceInMeters
import com.example.wellness_phone.util.dwellFraction
import com.example.wellness_phone.util.formatElapsed
import com.example.wellness_phone.util.isWithinQuestRadius

enum class LocationPermissionStatus { NOT_REQUESTED, GRANTED, DENIED }

enum class QuestStatus { ACTIVE, IN_PROGRESS, COMPLETED }

/** A user task from Room (`tasks` + `task_completions`), displayed in the Tasks tab. */
data class UserTaskItem(
    val id: Long,
    val title: String,
    val durationMinutes: Int,
    val place: TaskPlace?,
    val isCompleted: Boolean,
)

/** One-shot camera target request. [token] increments per request so identical targets still trigger. */
data class CameraFocus(
    val target: GeoPoint,
    val token: Long,
)

data class DwellProgress(
    val questId: String,
    val elapsedMillis: Long,
    val requiredMillis: Long,
) {
    val fraction: Float get() = dwellFraction(elapsedMillis, requiredMillis)
    val elapsedLabel: String get() = formatElapsed(elapsedMillis)
    val requiredLabel: String get() = formatElapsed(requiredMillis)
}

const val USER_TASK_PIN_PREFIX = "task-"

data class MapUiState(
    val userTasks: List<UserTaskItem> = emptyList(),
    val quests: List<Quest> = emptyList(),
    val questSource: QuestSource? = null,
    val selectedQuestId: String? = null,
    val userLocation: GeoPoint? = null,
    val locationPermission: LocationPermissionStatus = LocationPermissionStatus.NOT_REQUESTED,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val isCheckingLocation: Boolean = false,
    val isDebugBuild: Boolean = false,
    val cameraFocus: CameraFocus? = null,
    val dwellMode: DwellMode = DwellMode.REAL,
    val dwell: DwellProgress? = null,
    /** One-shot snackbar message; cleared by UI via `onMessageShown()`. */
    val message: String? = null,
) {
    val selectedQuest: Quest?
        get() = selectedQuestId?.let(::questById)

    val isSelectedUserTask: Boolean
        get() = selectedQuestId?.startsWith(USER_TASK_PIN_PREFIX) == true

    val dwellQuest: Quest?
        get() = dwell?.questId?.let(::questById)

    val distanceToSelectedMeters: Double?
        get() = selectedQuest?.let(::distanceTo)

    val isUserAtSelectedQuest: Boolean
        get() = selectedQuest?.let(::isUserAt) ?: false

    val selectedDwell: DwellProgress?
        get() = dwell?.takeIf { it.questId == selectedQuestId }

    val completedPlaceTaskCount: Int
        get() = userTasks.count { it.place != null && it.isCompleted }

    val totalPlaceTaskCount: Int
        get() = userTasks.count { it.place != null }

    val activeTaskCount: Int
        get() = userTasks.count { !it.isCompleted }

    val completedTaskCount: Int
        get() = userTasks.count { it.isCompleted }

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
}
