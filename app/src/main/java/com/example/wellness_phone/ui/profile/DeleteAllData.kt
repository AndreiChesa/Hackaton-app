package com.example.wellness_phone.ui.profile

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.SettingsRepository
import java.io.File

private const val PREFS_FOLDER = "shared_prefs"
private const val PREFS_SUFFIX = ".xml"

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
