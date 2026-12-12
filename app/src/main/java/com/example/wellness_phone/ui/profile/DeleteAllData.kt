package com.example.wellness_phone.ui.profile

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.android.MapLibre
import org.maplibre.android.offline.OfflineManager
import java.io.File
import kotlin.coroutines.resume

private const val PREFS_FOLDER = "shared_prefs"
private const val PREFS_SUFFIX = ".xml"
private const val MAP_CACHE_RESET_TIMEOUT_MS = 5_000L

/**
 * Empties every table and every preference file, then writes a fresh settings row (new install id,
 * onboarding not done), so the app opens at onboarding. Blocking: call it off the main thread.
 */
suspend fun deleteAllData(database: AppDatabase, preferences: List<SharedPreferences>, settings: SettingsRepository) {
    database.clearAllTables()
    // Cleared through the editor, not by deleting the files, so the copies the app holds in memory are emptied too.
    preferences.forEach { it.edit(commit = true) { clear() } }
    settings.settings()
}

/** Every preference file the app has written, whichever part of the app made it. */
fun appPreferenceFiles(context: Context): List<SharedPreferences> =
    File(context.dataDir, PREFS_FOLDER).list().orEmpty()
        .filter { it.endsWith(PREFS_SUFFIX) }
        .map { context.getSharedPreferences(it.removeSuffix(PREFS_SUFFIX), Context.MODE_PRIVATE) }

/**
 * Empties the map's tile cache (files/mbgl-offline.db). The open map holds that file, so MapLibre deletes and
 * recreates it rather than the file being removed from under it; the map keeps working afterwards.
 */
suspend fun clearMapTileCache(context: Context) {
    withContext(Dispatchers.Main) {
        MapLibre.getInstance(context.applicationContext)
        // A reset that never answers must not keep the app from opening at onboarding.
        withTimeoutOrNull(MAP_CACHE_RESET_TIMEOUT_MS) { resetMapDatabase(context) }
    }
}

private suspend fun resetMapDatabase(context: Context) {
    suspendCancellableCoroutine { done ->
        OfflineManager.getInstance(context.applicationContext).resetDatabase(
            object : OfflineManager.FileSourceCallback {
                override fun onSuccess() = done.resume(Unit)

                // Nothing to tell the user: the rest of their data is already gone, and the cache refills by itself.
                override fun onError(message: String) = done.resume(Unit)
            },
        )
    }
}
