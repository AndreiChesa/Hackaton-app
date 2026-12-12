package com.example.wellness_phone.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Counts rewrites of past days' hourly usage (demo data loaded or cleared). The risk grid only reads past days,
 * so normal polling never changes it; this is what tells caches and screens to rebuild before the next day.
 */
class UsageHistoryChanges {
    private val version = MutableStateFlow(0)

    val versions: StateFlow<Int> = version.asStateFlow()

    fun markChanged() {
        version.update { it + 1 }
    }
}
