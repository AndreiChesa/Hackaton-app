package com.example.wellness_phone.nudge

data class NudgeTask(val title: String, val minutes: Int)

// Replaced by a source that reads the tasks table once the Tasks tab (#12) lands.
interface NudgeTaskSource {
    suspend fun tasks(): List<NudgeTask>
}

object PlaceholderTaskSource : NudgeTaskSource {
    override suspend fun tasks() = listOf(
        NudgeTask("Take a short walk", 10),
        NudgeTask("Read a few pages of a book", 10),
        NudgeTask("Call someone you care about", 5),
    )
}

// Rotates through the tasks so consecutive nudges do not always offer the same one.
fun pickTask(tasks: List<NudgeTask>, nudgeId: Long): NudgeTask? {
    if (tasks.isEmpty()) return null
    return tasks[(nudgeId % tasks.size).toInt()]
}
