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
        assertEquals(setOf(PlaceCategory.SPORT), placeCategoriesFor(listOf("sport")))
        assertEquals(setOf(PlaceCategory.MUSEUM, PlaceCategory.CINEMA), placeCategoriesFor(listOf("culture")))
        assertEquals(setOf(PlaceCategory.PARK), placeCategoriesFor(listOf("outdoors")))
    }

    @Test
    fun `keywords match the start of a word, in any case`() {
        assertEquals(setOf(PlaceCategory.CAFE), placeCategoriesFor(listOf("Board games")))
        assertEquals(setOf(PlaceCategory.SPORT), placeCategoriesFor(listOf("YOGA")))
        assertEquals(setOf(PlaceCategory.PARK), placeCategoriesFor(listOf("trail running")))
    }

    @Test
    fun `a keyword inside another word does not match`() {
        // "party" and "smart" both contain "art", but not at the start of a word.
        assertEquals(PlaceCategory.entries.toSet(), placeCategoriesFor(listOf("party", "smart home")))
    }

    @Test
    fun `no interests or no match shows every category`() {
        assertEquals(PlaceCategory.entries.toSet(), placeCategoriesFor(emptyList()))
        assertEquals(PlaceCategory.entries.toSet(), placeCategoriesFor(listOf("guitar")))
    }
}
