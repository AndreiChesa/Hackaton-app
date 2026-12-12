package com.example.wellness_phone.util

import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DwellTimerTest {

    private val degreesPerMeter = 180.0 / (Math.PI * EARTH_RADIUS_METERS)

    private val gheorgheni = Quest("gheorgheni", "18 Gym Gheorgheni", "Aleea Detunata 1, Cluj-Napoca", 46.7671, 23.6252)
    private val dorobanti = Quest("dorobanti", "18 Gym Dorobanti", "Calea Dorobanților 105, Cluj-Napoca", 46.776506, 23.612094)
    private val gyms = listOf(gheorgheni, dorobanti)

    private fun Quest.metersNorth(meters: Double) = GeoPoint(latitude + meters * degreesPerMeter, longitude)

    // --- Ce sală e în rază ---

    @Test
    fun `user inside the gym is in its radius`() {
        assertEquals(gheorgheni, findQuestInRadius(gheorgheni.metersNorth(0.0), gyms))
    }

    @Test
    fun `100 m radius tolerates indoor GPS drift`() {
        assertEquals(gheorgheni, findQuestInRadius(gheorgheni.metersNorth(95.0), gyms))
    }

    @Test
    fun `user just outside 100 m is not in any radius`() {
        assertNull(findQuestInRadius(gheorgheni.metersNorth(105.0), gyms))
    }

    @Test
    fun `no location means no gym`() {
        assertNull(findQuestInRadius(null, gyms))
    }

    @Test
    fun `invalid location means no gym instead of a crash`() {
        assertNull(findQuestInRadius(GeoPoint(200.0, 23.6), gyms))
    }

    @Test
    fun `completed gyms do not start a timer`() {
        val completed = gheorgheni.copy(isCompleted = true)

        assertNull(findQuestInRadius(gheorgheni.metersNorth(10.0), listOf(completed, dorobanti)))
    }

    @Test
    fun `excluded gyms are skipped`() {
        assertNull(findQuestInRadius(gheorgheni.metersNorth(10.0), gyms, excludedIds = setOf(gheorgheni.id)))
    }

    @Test
    fun `when two gyms are in radius the nearest one wins`() {
        val nearby = gheorgheni.copy(id = "nearby", latitude = gheorgheni.latitude + 60 * degreesPerMeter)
        val user = gheorgheni.metersNorth(40.0) // 40 m de Gheorgheni, 20 m de „nearby”

        assertEquals(nearby, findQuestInRadius(user, listOf(gheorgheni, nearby)))
    }

    // --- Pornire / continuare / resetare ---

    @Test
    fun `entering the radius starts a session now`() {
        assertEquals(DwellSession(gheorgheni.id, 5_000), nextDwellSession(null, gheorgheni, nowMillis = 5_000))
    }

    @Test
    fun `staying in the radius keeps the original start time`() {
        val session = DwellSession(gheorgheni.id, 1_000)

        assertSame(session, nextDwellSession(session, gheorgheni, nowMillis = 60_000))
    }

    @Test
    fun `leaving the radius resets the timer`() {
        assertNull(nextDwellSession(DwellSession(gheorgheni.id, 1_000), null, nowMillis = 60_000))
    }

    @Test
    fun `moving straight into another gym starts a new session`() {
        val next = nextDwellSession(DwellSession(gheorgheni.id, 1_000), dorobanti, nowMillis = 60_000)

        assertEquals(DwellSession(dorobanti.id, 60_000), next)
    }

    // --- Prag: 15 minute real, 10 secunde demo ---

    @Test
    fun `real mode completes after exactly 15 minutes`() {
        val session = DwellSession(gheorgheni.id, startedAtMillis = 0)

        assertFalse(session.isComplete(nowMillis = 15 * 60_000L - 1, mode = DwellMode.REAL))
        assertTrue(session.isComplete(nowMillis = 15 * 60_000L, mode = DwellMode.REAL))
    }

    @Test
    fun `demo mode completes after 10 seconds`() {
        val session = DwellSession(gheorgheni.id, startedAtMillis = 0)

        assertFalse(session.isComplete(nowMillis = 9_999, mode = DwellMode.DEMO))
        assertTrue(session.isComplete(nowMillis = 10_000, mode = DwellMode.DEMO))
    }

    @Test
    fun `elapsed time is never negative`() {
        assertEquals(0L, DwellSession(gheorgheni.id, startedAtMillis = 5_000).elapsedMillis(nowMillis = 1_000))
    }

    // --- Afișare ---

    @Test
    fun `fraction is clamped between 0 and 1`() {
        assertEquals(0.5f, dwellFraction(5_000, 10_000), 1e-6f)
        assertEquals(1f, dwellFraction(20_000, 10_000), 1e-6f)
        assertEquals(0f, dwellFraction(-5, 10_000), 1e-6f)
        assertEquals(1f, dwellFraction(0, 0), 1e-6f)
    }

    @Test
    fun `elapsed time is formatted as MM SS`() {
        assertEquals("00:00", formatElapsed(0))
        assertEquals("00:09", formatElapsed(9_999))
        assertEquals("01:05", formatElapsed(65_000))
        assertEquals("15:00", formatElapsed(DwellMode.REAL.requiredMillis))
    }

    @Test
    fun `durations are written in Romanian words`() {
        assertEquals("15 minute", formatDurationWords(DwellMode.REAL.requiredMillis))
        assertEquals("10 secunde", formatDurationWords(DwellMode.DEMO.requiredMillis))
        assertEquals("1 minut", formatDurationWords(60_000))
        assertEquals("1 secundă", formatDurationWords(1_000))
    }
}
