package com.example.wellness_phone.nudge

data class NudgeTask(val title: String, val minutes: Int)

// Replaced by a source that reads the tasks table once the Tasks tab (#12) lands.
interface NudgeTaskSource {
    suspend fun tasks(): List<NudgeTask>
}

object PlaceholderTaskSource : NudgeTaskSource {
    override suspend fun tasks() = listOf(
        NudgeTask("Ieși la o plimbare scurtă", 10),
        NudgeTask("Citește câteva pagini dintr-o carte", 10),
        NudgeTask("Sună pe cineva drag", 5),
    )
}

// Rotates through the tasks so consecutive nudges do not always offer the same one.
fun pickTask(tasks: List<NudgeTask>, nudgeId: Long): NudgeTask? {
    if (tasks.isEmpty()) return null
    return tasks[(nudgeId % tasks.size).toInt()]
}
