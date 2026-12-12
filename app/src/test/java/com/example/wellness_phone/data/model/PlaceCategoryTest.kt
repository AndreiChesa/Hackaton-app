package com.example.wellness_phone.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceCategoryTest {

    @Test
    fun `the source's own category wins over the name`() {
        assertEquals(PlaceCategory.GYM, placeCategoryOf("Central Park", knownCategory = PlaceCategory.GYM))
    }

    @Test
    fun `keywords in the name pick the category`() {
        assertEquals(PlaceCategory.GYM, placeCategoryOf("18 Gym Gheorgheni"))
        assertEquals(PlaceCategory.GYM, placeCategoryOf("World Class Fitness"))
        assertEquals(PlaceCategory.PARK, placeCategoryOf("Parcul Central"))
        assertEquals(PlaceCategory.PARK, placeCategoryOf("Evening walk"))
        assertEquals(PlaceCategory.LIBRARY, placeCategoryOf("Biblioteca Județeană"))
        assertEquals(PlaceCategory.LIBRARY, placeCategoryOf("Read a book"))
        assertEquals(PlaceCategory.CAFE, placeCategoryOf("Café Olivo"))
        assertEquals(PlaceCategory.CAFE, placeCategoryOf("Coffee with Ana"))
    }

    @Test
    fun `the hackathon wins over other keywords`() {
        assertEquals(PlaceCategory.HACKATHON, placeCategoryOf("Hackathon"))
        assertEquals(PlaceCategory.HACKATHON, placeCategoryOf("Hackathon at the library"))
    }

    @Test
    fun `only whole words count`() {
        assertEquals(PlaceCategory.GENERIC, placeCategoryOf("Sparkle"))
        assertEquals(PlaceCategory.GENERIC, placeCategoryOf("Salad bar"))
    }

    @Test
    fun `the user's own place that matches nothing gets the flag`() {
        assertEquals(PlaceCategory.OWN_PIN, placeCategoryOf("Call grandma", isOwnTask = true))
        assertEquals(PlaceCategory.PARK, placeCategoryOf("Park run", isOwnTask = true))
    }

    @Test
    fun `a place that matches nothing gets the plain dot`() {
        assertEquals(PlaceCategory.GENERIC, placeCategoryOf("Somewhere"))
        assertEquals(PlaceCategory.GENERIC, placeCategoryOf(""))
    }
}
