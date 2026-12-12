package com.example.wellness_phone.data.model

enum class QuestSource { AZURE_MAPS, LOCAL_FALLBACK }

enum class FallbackReason { MISSING_API_KEY, REQUEST_FAILED, NO_RESULTS }

data class QuestCatalog(
    val quests: List<Quest>,
    val source: QuestSource,
    val fallbackReason: FallbackReason? = null,
)
