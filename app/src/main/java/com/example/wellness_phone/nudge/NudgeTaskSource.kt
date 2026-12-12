package com.example.wellness_phone.nudge

import com.example.wellness_phone.data.TaskEntity
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.TasksRepository
import kotlinx.coroutines.flow.first
import java.time.Instant

// taskId is null for a placeholder, which is not in the user's task list yet.
data class NudgeTask(val title: String, val minutes: Int, val taskId: Long? = null)

// Offered while the user has no active tasks of their own.
val PLACEHOLDER_TASKS = listOf(
    NudgeTask("Go for a walk", 10),
    NudgeTask("Read 10 pages", 10),
    NudgeTask("Call a friend", 5),
)

// A place seen on the Map, offered as somewhere to go while the user has no tasks of their own (#38).
const val PLACE_VISIT_MINUTES = 30

// For the pause screen and the heads-up. Offering a task never completes it; that is the Tasks tab's job.
// lastSeenPlaces comes from the Map's cache: no location is read here (#1).
suspend fun activeTasksOrPlaceholders(
    tasks: TasksRepository,
    doneSince: Instant,
    lastSeenPlaces: suspend () -> List<String> = { emptyList() },
): List<NudgeTask> {
    val active = tasks.observeActiveTasks().first()
    if (active.isEmpty()) return placeVisits(lastSeenPlaces()).ifEmpty { PLACEHOLDER_TASKS }
    val doneIds = tasks.observeCompletionsSince(doneSince).first().map { it.taskId }.toSet()
    return tasksToOffer(active, doneIds)
}

/**
 * The user's own active tasks not done yet today; suggested ones (demo data included) only when none of their own
 * is open, and the placeholders only when there are no active tasks at all.
 */
fun tasksToOffer(active: List<TaskEntity>, doneIds: Set<Long>): List<NudgeTask> {
    if (active.isEmpty()) return PLACEHOLDER_TASKS
    val open = active.filter { it.id !in doneIds }
    val ownOpen = open.filter { it.source == TaskSource.OWN }
    return ownOpen.ifEmpty { open }.map { NudgeTask(it.title, it.durationMinutes, it.id) }
}

fun placeVisits(placeNames: List<String>): List<NudgeTask> =
    placeNames.map { NudgeTask("Go to $it", PLACE_VISIT_MINUTES) }

// Rotates through the tasks so consecutive pause screens do not always offer the same one.
fun pickTask(tasks: List<NudgeTask>, nudgeId: Long): NudgeTask? {
    if (tasks.isEmpty()) return null
    return tasks[(nudgeId % tasks.size).toInt()]
}
