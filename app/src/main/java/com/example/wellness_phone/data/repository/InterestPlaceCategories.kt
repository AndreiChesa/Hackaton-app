package com.example.wellness_phone.data.repository

import com.example.wellness_phone.data.model.PlaceCategory

/**
 * Interests are free text from onboarding and Profile, so a kind of place matches when one of its keywords
 * starts a word of the interest: "reading" matches "read", "board games" matches "game", "party" does not match "art".
 * Groups from #38: social → cafés; sport → gyms and sports centres; culture → museums, cinemas; outdoors → parks; reading → libraries.
 * (Different from the words in PlaceCategory.kt, which pick a pictogram from a place's own name.)
 */
val InterestKeywords: Map<PlaceCategory, List<String>> = mapOf(
    PlaceCategory.CAFE to listOf("social", "friend", "people", "coffee", "cafe", "café", "tea", "board game", "game", "chat"),
    PlaceCategory.GYM to listOf("sport", "gym", "fitness", "workout", "climb", "yoga", "pilates", "swim", "football", "basketball", "tennis", "dance"),
    PlaceCategory.LIBRARY to listOf("read", "book", "library", "study", "writ", "learn"),
    PlaceCategory.MUSEUM to listOf("museum", "art", "history", "culture", "paint", "draw", "photo"),
    PlaceCategory.CINEMA to listOf("cinema", "film", "movie", "culture"),
    PlaceCategory.PARK to listOf("walk", "outdoor", "nature", "park", "hik", "run", "jog", "cycl", "bike", "picnic"),
)

/** The searchable kinds that match at least one interest; all of them when nothing matches, so the map is never empty. */
fun placeCategoriesFor(interests: List<String>): Set<PlaceCategory> {
    val searchable = PlaceCategory.entries.filter { it in SearchablePlaceCategories }
    val matched = searchable.filter { category ->
        interests.any { interest -> InterestKeywords[category].orEmpty().any { interest.startsWordWith(it) } }
    }
    return matched.ifEmpty { searchable }.toSet()
}

private fun String.startsWordWith(keyword: String): Boolean =
    Regex("""(^|[^\p{L}])${Regex.escape(keyword)}""", RegexOption.IGNORE_CASE).containsMatchIn(this)
