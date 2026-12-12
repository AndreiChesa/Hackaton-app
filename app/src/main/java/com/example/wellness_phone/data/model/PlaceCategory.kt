package com.example.wellness_phone.data.model

import java.text.Normalizer
import java.util.Locale

/** What kind of place a pin is, so the map can draw a pictogram in it. Kept in memory only, never stored. */
enum class PlaceCategory { HACKATHON, GYM, PARK, LIBRARY, CAFE, MUSEUM, CINEMA, OWN_PIN, GENERIC }

// Whole words, checked in this order, so "Hackathon at the library" is the hackathon. English and Romanian, no diacritics.
private val CategoryKeywords: List<Pair<PlaceCategory, Set<String>>> = listOf(
    PlaceCategory.HACKATHON to setOf("hackathon", "hackaton"),
    PlaceCategory.GYM to setOf("gym", "gyms", "fitness", "sala", "workout", "crossfit"),
    PlaceCategory.PARK to setOf("park", "parks", "parc", "parcul", "garden", "gradina", "walk", "walking", "plimbare", "forest", "padure"),
    PlaceCategory.LIBRARY to setOf("library", "biblioteca", "book", "books", "carte", "carti", "read", "reading", "lectura"),
    PlaceCategory.CAFE to setOf("cafe", "coffee", "cafenea", "food", "restaurant", "bistro", "bakery", "brutarie", "brunch"),
    PlaceCategory.MUSEUM to setOf("museum", "muzeu", "muzeul", "gallery", "galeria", "exhibition", "expozitie"),
    PlaceCategory.CINEMA to setOf("cinema", "movie", "movies", "film", "filme"),
)

private val Word = Regex("""[\p{L}\p{N}]+""")
private val CombiningMarks = Regex("""\p{Mn}+""")

/**
 * The place's source decides when it knows ([knownCategory], e.g. the gym search); otherwise words in its name do.
 * Only whole words count, so "Sparkle" is not a park and "Salad" is not a gym.
 * A task the user placed themselves that matches nothing gets the flag.
 */
fun placeCategoryOf(
    name: String,
    knownCategory: PlaceCategory = PlaceCategory.GENERIC,
    isOwnTask: Boolean = false,
): PlaceCategory {
    if (knownCategory != PlaceCategory.GENERIC) return knownCategory
    val words = Word.findAll(plainLowercase(name)).map { it.value }.toList()
    val match = CategoryKeywords.firstOrNull { (_, keywords) ->
        words.any { it in keywords }
    }
    return match?.first ?: if (isOwnTask) PlaceCategory.OWN_PIN else PlaceCategory.GENERIC
}

private fun plainLowercase(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(CombiningMarks, "").lowercase(Locale.ROOT)
