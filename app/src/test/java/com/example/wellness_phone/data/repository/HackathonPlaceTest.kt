package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.TaskPlace
import com.example.wellness_phone.data.TasksRepository
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.viewmodel.FakeTaskDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class HackathonPlaceTest {

    private val tasks = TasksRepository(FakeTaskDao(), Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC))
    private val spot = GeoPoint(46.7700, 23.5900)

    @Test
    fun `no venue is built in while the constant is left empty`() {
        assertNull(HACKATHON_VENUE)
        assertTrue(builtInPlaces().isEmpty())
    }

    @Test
    fun `a set venue becomes one hackathon place`() {
        val place = builtInPlaces(TaskPlace("Venue", 46.77, 23.59)).single()

        assertEquals(HACKATHON_TITLE, place.title)
        assertEquals("Venue", place.address)
        assertEquals(PlaceCategory.HACKATHON, place.category)
    }

    @Test
    fun `pinning the hackathon adds a place task at that spot`() = runTest {
        val replaced = pinHackathonAt(tasks, spot)

        val task = tasks.observeActiveTasks().first().single()
        assertFalse(replaced)
        assertEquals(HACKATHON_TITLE, task.title)
        assertEquals(spot.latitude, task.place!!.latitude, 0.0)
        assertEquals(spot.longitude, task.place!!.longitude, 0.0)
    }

    @Test
    fun `pinning it again replaces the earlier hackathon pin and keeps other tasks`() = runTest {
        tasks.addTask("Read a book", 10)
        pinHackathonAt(tasks, GeoPoint(46.7500, 23.6000))

        val replaced = pinHackathonAt(tasks, spot)

        val active = tasks.observeActiveTasks().first()
        assertTrue(replaced)
        assertEquals(listOf("Read a book", HACKATHON_TITLE), active.map { it.title })
        assertEquals(spot.latitude, active.last().place!!.latitude, 0.0)
    }
}
