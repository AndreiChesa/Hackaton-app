package com.example.wellness_phone.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationUtilsTest {

    // Piața Unirii și Grădina Botanică, Cluj-Napoca
    private val unirii = 46.7694 to 23.5899
    private val botanica = 46.7622 to 23.5884

    // Câte grade de latitudine înseamnă un metru pe sfera de rază EARTH_RADIUS_METERS
    private val degreesPerMeter = 180.0 / (Math.PI * EARTH_RADIUS_METERS)

    @Test
    fun `distance between the same point is zero`() {
        assertEquals(0.0, distanceInMeters(unirii.first, unirii.second, unirii.first, unirii.second), 1e-9)
    }

    @Test
    fun `one degree of latitude is about 111_195 meters`() {
        assertEquals(111_194.93, distanceInMeters(46.0, 23.0, 47.0, 23.0), 0.5)
    }

    @Test
    fun `known distance between Piata Unirii and Gradina Botanica`() {
        assertEquals(808.7, distanceInMeters(unirii.first, unirii.second, botanica.first, botanica.second), 1.0)
    }

    @Test
    fun `distance is symmetric`() {
        val there = distanceInMeters(unirii.first, unirii.second, botanica.first, botanica.second)
        val back = distanceInMeters(botanica.first, botanica.second, unirii.first, unirii.second)
        assertEquals(there, back, 1e-9)
    }

    @Test
    fun `user 90 m away is within the default 100 m radius`() {
        val userLat = unirii.first + 90 * degreesPerMeter
        assertTrue(isWithinQuestRadius(userLat, unirii.second, unirii.first, unirii.second))
    }

    @Test
    fun `user 110 m away is outside the default 100 m radius`() {
        val userLat = unirii.first + 110 * degreesPerMeter
        assertFalse(isWithinQuestRadius(userLat, unirii.second, unirii.first, unirii.second))
    }

    @Test
    fun `user exactly at the quest is within radius`() {
        assertTrue(isWithinQuestRadius(unirii.first, unirii.second, unirii.first, unirii.second))
    }

    @Test
    fun `custom radius is respected`() {
        val userLat = unirii.first + 70 * degreesPerMeter
        assertFalse(isWithinQuestRadius(userLat, unirii.second, unirii.first, unirii.second, radiusMeters = 50.0))
        assertTrue(isWithinQuestRadius(userLat, unirii.second, unirii.first, unirii.second, radiusMeters = 75.0))
    }

    @Test
    fun `latitude outside range throws`() {
        assertThrows(IllegalArgumentException::class.java) {
            distanceInMeters(91.0, 23.0, 46.0, 23.0)
        }
    }

    @Test
    fun `longitude outside range throws`() {
        assertThrows(IllegalArgumentException::class.java) {
            distanceInMeters(46.0, 23.0, 46.0, -181.0)
        }
    }

    @Test
    fun `NaN coordinate throws`() {
        assertThrows(IllegalArgumentException::class.java) {
            isWithinQuestRadius(Double.NaN, 23.0, 46.0, 23.0)
        }
    }

    @Test
    fun `negative radius throws`() {
        assertThrows(IllegalArgumentException::class.java) {
            isWithinQuestRadius(46.0, 23.0, 46.0, 23.0, radiusMeters = -1.0)
        }
    }

    @Test
    fun `isValidCoordinate accepts limits and rejects values outside`() {
        assertTrue(isValidCoordinate(90.0, 180.0))
        assertTrue(isValidCoordinate(-90.0, -180.0))
        assertFalse(isValidCoordinate(90.1, 0.0))
        assertFalse(isValidCoordinate(0.0, 180.1))
    }

    @Test
    fun `formatDistance uses meters below 1 km and km above`() {
        assertEquals("350 m", formatDistance(349.6))
        assertEquals("1.5 km", formatDistance(1_530.0))
    }
}
