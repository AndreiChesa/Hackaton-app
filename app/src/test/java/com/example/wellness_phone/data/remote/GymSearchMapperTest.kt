package com.example.wellness_phone.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GymSearchMapperTest {

    private fun result(
        name: String? = "18 Gym",
        id: String? = "id-1",
        lat: Double? = 46.77,
        lon: Double? = 23.6,
        address: AddressDto? = AddressDto(streetName = "Strada Fabricii", streetNumber = "13", municipality = "Cluj-Napoca"),
    ) = SearchResultDto(
        type = "POI",
        id = id,
        poi = name?.let { PoiDto(it) },
        address = address,
        position = PositionDto(lat, lon),
    )

    // --- Real Azure Maps response ---

    @Test
    fun `real Azure response keeps only the 18 GYM locations`() {
        val gyms = AzureFixtures.searchResults.toGymQuests()

        assertEquals(AzureFixtures.GYM_COUNT, gyms.size)
        assertTrue(gyms.none { it.id == AzureFixtures.KANGOO_ID || it.id == AzureFixtures.PLAYTOPIA_ID })
        assertTrue(gyms.none { it.isCompleted })
    }

    @Test
    fun `real Azure response gets short, distinct gym names`() {
        val titles = AzureFixtures.searchResults.toGymQuests().map { it.title }.toSet()

        assertEquals(
            setOf(
                "18 Gym · Aurel Vlaicu",
                "18 Gym · Fabricii",
                "18 Gym Gheorgheni",
                "18 Gym · Calea Turzii",
                "18 Gym Dorobanti",
                "18 Gym · Taberei",
                "18 Gym Buna Ziua",
            ),
            titles,
        )
    }

    @Test
    fun `real Azure response maps name, address and coordinates`() {
        val gym = AzureFixtures.searchResults.toGymQuests().first { it.id == "oyieBVX0P0DCxibWDLJt4Q" }

        assertEquals("18 Gym · Aurel Vlaicu", gym.title)
        assertEquals("Strada Aurel Vlaicu 25, Cluj-Napoca", gym.address)
        assertEquals(46.780767, gym.latitude, 1e-9)
        assertEquals(23.625387, gym.longitude, 1e-9)
    }

    // --- Filtering ---

    @Test
    fun `empty result list gives no gyms`() {
        assertTrue(emptyList<SearchResultDto>().toGymQuests().isEmpty())
    }

    @Test
    fun `name variants of 18 GYM are recognised`() {
        listOf("18 GYM", "18gym Mărăști", "18 Gym-Gheorgheni", "Sala 18 Gym").forEach {
            assertTrue("$it ar trebui păstrat", result(name = it).toGymQuest() != null)
        }
    }

    @Test
    fun `places that only look similar are ignored`() {
        listOf("Club Kangoo Jumps", "Playtopia Cluj", "World Class Gym", "Sala 218 Gym", "18 gymnasium").forEach {
            assertNull("$it ar trebui ignorat", result(name = it).toGymQuest())
        }
    }

    @Test
    fun `result without a name is ignored`() {
        assertNull(result(name = null).toGymQuest())
    }

    @Test
    fun `result without coordinates is ignored`() {
        assertNull(result(lat = null).toGymQuest())
        assertNull(result(lon = null).toGymQuest())
    }

    @Test
    fun `result with invalid coordinates is ignored`() {
        assertNull(result(lat = 120.0).toGymQuest())
        assertNull(result(lon = -200.0).toGymQuest())
    }

    @Test
    fun `duplicate ids are kept only once`() {
        val gyms = listOf(result(id = "same"), result(id = "same", name = "18 Gym Copie")).toGymQuests()

        assertEquals(1, gyms.size)
    }

    @Test
    fun `missing id gets a stable id from the coordinates`() {
        val first = result(id = null).toGymQuest()!!
        val second = result(id = " ").toGymQuest()!!

        assertTrue(first.id.isNotBlank())
        assertEquals(first.id, second.id)
    }

    // --- Name and address ---

    @Test
    fun `generic name is completed with the street`() {
        assertEquals("18 Gym · Fabricii", gymDisplayName("18 Gym", "Strada Fabricii"))
        assertEquals("18 Gym · Calea Turzii", gymDisplayName("18 Gym", "Calea Turzii"))
    }

    @Test
    fun `generic name without a street stays generic`() {
        assertEquals("18 Gym", gymDisplayName("18 Gym", null))
        assertEquals("18 Gym", gymDisplayName("18GYM", "  "))
    }

    @Test
    fun `dash and city suffix are cleaned from the name`() {
        assertEquals("18 Gym Gheorgheni", gymDisplayName("18 Gym-Gheorgheni", "Aleea Detunata"))
        assertEquals("18 Gym Buna Ziua", gymDisplayName("18 Gym Buna Ziua Cluj Napoca", "Strada Erkel Ferenc"))
    }

    @Test
    fun `address uses street, number and city`() {
        val address = AddressDto(streetName = "Calea Dorobanților", streetNumber = "105", municipality = "Cluj-Napoca")

        assertEquals("Calea Dorobanților 105, Cluj-Napoca", formatGymAddress(address))
    }

    @Test
    fun `address without a street falls back to the full Azure address`() {
        val address = AddressDto(municipality = "Cluj-Napoca", freeformAddress = "Cluj-Napoca, Jud. Cluj")

        assertEquals("Cluj-Napoca, Jud. Cluj", formatGymAddress(address))
    }

    @Test
    fun `missing address gives an empty text, not a crash`() {
        assertEquals("", formatGymAddress(null))
        assertFalse(result(address = null).toGymQuest()!!.address.isNotEmpty())
    }
}
