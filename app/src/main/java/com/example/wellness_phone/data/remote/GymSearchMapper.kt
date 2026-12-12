package com.example.wellness_phone.data.remote

import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.util.isValidCoordinate

/** „18 Gym”, „18 GYM”, „18gym”, „18 Gym-Gheorgheni”… dar nu „Club Kangoo Jumps” sau „Bulevardul Muncii 18”. */
private val GymNamePattern = Regex("""\b18\s*-?\s*gym\b""", RegexOption.IGNORE_CASE)
private val GenericGymName = Regex("""^18\s*-?\s*gym$""", RegexOption.IGNORE_CASE)
private val GymPrefixWithDash = Regex("""^18\s*gym\s*[-–]\s*""", RegexOption.IGNORE_CASE)
private val CitySuffix = Regex("""\s+cluj[\s-]*napoca$""", RegexOption.IGNORE_CASE)
private val Whitespace = Regex("""\s+""")

/**
 * Păstrează doar sălile 18 GYM din rezultatele Azure Maps și le transformă în quest-uri.
 * Rezultatele fără nume, fără coordonate valide sau duplicate sunt ignorate.
 */
fun List<SearchResultDto>.toGymQuests(): List<Quest> =
    mapNotNull { it.toGymQuest() }.distinctBy { it.id }

internal fun SearchResultDto.toGymQuest(): Quest? {
    val name = poi?.name?.takeIf { GymNamePattern.containsMatchIn(it) } ?: return null
    val lat = position?.lat ?: return null
    val lon = position.lon ?: return null
    if (!isValidCoordinate(lat, lon)) return null

    return Quest(
        id = id?.takeIf { it.isNotBlank() } ?: "18gym-$lat-$lon",
        title = gymDisplayName(name, address?.streetName),
        address = formatGymAddress(address),
        latitude = lat,
        longitude = lon,
    )
}

/**
 * Nume scurt și unic pentru listă: mai multe săli se numesc doar „18 Gym”, așa că le deosebim după stradă.
 * Ex: „18 Gym” + „Strada Aurel Vlaicu” → „18 Gym · Aurel Vlaicu”; „18 Gym-Gheorgheni” → „18 Gym Gheorgheni”.
 */
fun gymDisplayName(rawName: String, streetName: String?): String {
    val name = rawName.trim()
        .replace(GymPrefixWithDash, "18 Gym ")
        .replace(CitySuffix, "")
        .replace(Whitespace, " ")
        .trim()
    if (!GenericGymName.matches(name)) return name

    val street = streetName?.trim()?.removePrefix("Strada ")?.trim()
    return if (street.isNullOrEmpty()) "18 Gym" else "18 Gym · $street"
}

/** Ex: „Strada Aurel Vlaicu 25, Cluj-Napoca”. Fără stradă, folosește adresa completă de la Azure. */
fun formatGymAddress(address: AddressDto?): String {
    if (address == null) return ""
    val street = address.streetName?.trim().orEmpty()
    if (street.isEmpty()) return address.freeformAddress?.trim().orEmpty()

    val streetLine = listOf(street, address.streetNumber?.trim().orEmpty()).filter { it.isNotEmpty() }.joinToString(" ")
    return listOf(streetLine, address.municipality?.trim().orEmpty()).filter { it.isNotEmpty() }.joinToString(", ")
}
