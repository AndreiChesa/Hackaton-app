package com.example.wellness_phone.data.remote

import com.example.wellness_phone.data.model.PlaceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceSearchMapperTest {

    private fun result(
        id: String? = "abc",
        name: String? = "Cinema Victoria",
        lat: Double? = 46.77071,
        lon: Double? = 23.59609,
    ) = SearchResultDto(
        type = "POI",
        id = id,
        poi = PoiDto(name = name),
        address = AddressDto(streetName = "Bulevardul Eroilor", streetNumber = "51", municipality = "Cluj-Napoca"),
        position = PositionDto(lat = lat, lon = lon),
    )

    @Test
    fun `every café from the real response becomes a café place with a short address`() {
        val places = AzureFixtures.poiCafeResults.toPlaces(PlaceCategory.CAFE)

        assertEquals(6, places.size)
        assertTrue(places.all { it.category == PlaceCategory.CAFE })
        with(places.first()) {
            assertEquals("fnh3KzE5b0JsN9AWIz4Pyw", id)
            assertEquals("Bianco Milano", title)
            assertEquals("Piața Unirii 16, Cluj-Napoca", address)
            assertEquals(46.770019, latitude, 1e-9)
        }
    }

    @Test
    fun `a result keeps the category it was searched for`() {
        val place = result().toPlace(PlaceCategory.CINEMA)!!

        assertEquals(PlaceCategory.CINEMA, place.category)
        assertEquals("Bulevardul Eroilor 51, Cluj-Napoca", place.address)
    }

    @Test
    fun `results without a name, an id or valid coordinates are skipped`() {
        assertNull(result(name = "  ").toPlace(PlaceCategory.CINEMA))
        assertNull(result(id = null).toPlace(PlaceCategory.CINEMA))
        assertNull(result(lat = null).toPlace(PlaceCategory.CINEMA))
        assertNull(result(lat = 120.0).toPlace(PlaceCategory.CINEMA))
    }

    @Test
    fun `the same place twice is shown once`() {
        val places = listOf(result(), result()).toPlaces(PlaceCategory.CINEMA)

        assertEquals(1, places.size)
    }
}
