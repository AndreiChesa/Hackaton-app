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

// For the pause screen and the heads-up. Offering a task never completes it; that is the Tasks tab's job.
suspend fun activeTasksOrPlaceholders(tasks: TasksRepository, doneSince: Instant): List<NudgeTask> {
    val active = tasks.observeActiveTasks().first()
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

// Rotates through the tasks so consecutive pause screens do not always offer the same one.
fun pickTask(tasks: List<NudgeTask>, nudgeId: Long): NudgeTask? {
    if (tasks.isEmpty()) return null
    return tasks[(nudgeId % tasks.size).toInt()]
}
