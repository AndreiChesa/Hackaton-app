package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.PlaceCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class InterestPlaceCategoriesTest {

    @Test
    fun `the demo interests pick libraries and parks`() {
        assertEquals(
            setOf(PlaceCategory.LIBRARY, PlaceCategory.PARK),
            placeCategoriesFor(listOf("reading", "walking", "guitar")),
        )
    }

    @Test
    fun `each group from the issue maps to its places`() {
        assertEquals(setOf(PlaceCategory.CAFE), placeCategoriesFor(listOf("social")))
        assertEquals(setOf(PlaceCategory.GYM), placeCategoriesFor(listOf("sport")))
        assertEquals(setOf(PlaceCategory.MUSEUM, PlaceCategory.CINEMA), placeCategoriesFor(listOf("culture")))
        assertEquals(setOf(PlaceCategory.PARK), placeCategoriesFor(listOf("outdoors")))
    }

    @Test
    fun `keywords match the start of a word, in any case`() {
        assertEquals(setOf(PlaceCategory.CAFE), placeCategoriesFor(listOf("Board games")))
        assertEquals(setOf(PlaceCategory.GYM), placeCategoriesFor(listOf("YOGA")))
        assertEquals(setOf(PlaceCategory.PARK), placeCategoriesFor(listOf("trail running")))
    }

    @Test
    fun `a keyword inside another word does not match`() {
        // "party" and "smart" both contain "art", but not at the start of a word.
        assertEquals(SearchablePlaceCategories.keys, placeCategoriesFor(listOf("party", "smart home")))
    }

    @Test
    fun `every kind the map searches for has interest keywords, and only those`() {
        assertEquals(SearchablePlaceCategories.keys, InterestKeywords.keys)
    }

    @Test
    fun `no interests or no match shows every category`() {
        assertEquals(SearchablePlaceCategories.keys, placeCategoriesFor(emptyList()))
        assertEquals(SearchablePlaceCategories.keys, placeCategoriesFor(listOf("guitar")))
    }
}
