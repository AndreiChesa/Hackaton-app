package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.TaskPlace
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.model.Quest
import kotlinx.coroutines.flow.first

/**
 * The hackathon venue as a built-in place on the map. The team fills in the venue's name and coordinates,
 * e.g. `TaskPlace(name = "Venue name, street", latitude = 46.77, longitude = 23.59)`. While it is null there is no venue pin.
 */
val HACKATHON_VENUE: TaskPlace? = null

const val HACKATHON_TITLE = "Hackathon"
private const val HACKATHON_VENUE_ID = "built-in-hackathon-venue"
private const val HACKATHON_TASK_MINUTES = 60
private const val HACKATHON_SPOT_NAME = "Where the team is"

/** The built-in places that are not gyms: today only the hackathon venue, when it is set. */
fun builtInPlaces(venue: TaskPlace? = HACKATHON_VENUE): List<Quest> = listOfNotNull(
    venue?.let {
        Quest(
            id = HACKATHON_VENUE_ID,
            title = HACKATHON_TITLE,
            address = it.name,
            latitude = it.latitude,
            longitude = it.longitude,
            category = PlaceCategory.HACKATHON,
        )
    },
)

/**
 * Demo tool: a "Hackathon" place task at [point], added like a long-press on the map.
 * An earlier "Hackathon" place task is archived first, so there is only ever one. Returns whether one was replaced.
 */
suspend fun pinHackathonAt(tasks: TasksRepository, point: GeoPoint): Boolean {
    val earlier = tasks.observeActiveTasks().first().filter { it.title == HACKATHON_TITLE && it.place != null }
    earlier.forEach { tasks.archiveTask(it.id) }
    tasks.addTask(
        title = HACKATHON_TITLE,
        durationMinutes = HACKATHON_TASK_MINUTES,
        place = TaskPlace(name = HACKATHON_SPOT_NAME, latitude = point.latitude, longitude = point.longitude),
    )
    return earlier.isNotEmpty()
}
