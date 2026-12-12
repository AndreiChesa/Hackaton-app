package com.example.wellness_phone.data.model

/** De unde vine lista de quest-uri. */
enum class QuestSource { AZURE_MAPS, LOCAL_FALLBACK }

/** De ce s-a folosit lista locală în loc de Azure Maps. */
enum class FallbackReason { MISSING_API_KEY, REQUEST_FAILED, NO_RESULTS }

/** Quest-urile încărcate, plus sursa lor (ca UI-ul să poată anunța când lucrează cu date locale). */
data class QuestCatalog(
    val quests: List<Quest>,
    val source: QuestSource,
    val fallbackReason: FallbackReason? = null,
)
