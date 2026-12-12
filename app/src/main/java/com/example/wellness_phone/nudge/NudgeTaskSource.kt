package com.example.wellness_phone.nudge

import com.example.wellness_phone.data.TasksRepository
import kotlinx.coroutines.flow.first

data class NudgeTask(val title: String, val minutes: Int)

// Offered while the user has no active tasks of their own.
val PLACEHOLDER_TASKS = listOf(
    NudgeTask("Take a short walk", 10),
    NudgeTask("Read a few pages of a book", 10),
    NudgeTask("Call someone you care about", 5),
)

// For the pause screen and the heads-up. Offering a task never completes it; that is the Tasks tab's job.
suspend fun activeTasksOrPlaceholders(tasks: TasksRepository): List<NudgeTask> =
    tasks.observeActiveTasks().first().map { NudgeTask(it.title, it.durationMinutes) }.ifEmpty { PLACEHOLDER_TASKS }

// Rotates through the tasks so consecutive nudges do not always offer the same one.
fun pickTask(tasks: List<NudgeTask>, nudgeId: Long): NudgeTask? {
    if (tasks.isEmpty()) return null
    return tasks[(nudgeId % tasks.size).toInt()]
}
