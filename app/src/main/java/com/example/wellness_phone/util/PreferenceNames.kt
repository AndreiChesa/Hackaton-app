package com.example.wellness_phone.util

import java.text.Normalizer
import java.util.Locale

const val MAX_PREFERENCE_NAME_LENGTH = 30

enum class PreferenceNameError { EMPTY, TOO_LONG, DUPLICATE }

private val Whitespace = Regex("""\s+""")
private val CombiningMarks = Regex("""\p{Mn}+""")

/** Trims and collapses internal whitespace. */
fun cleanPreferenceName(raw: String): String = raw.trim().replace(Whitespace, " ")

/** Case- and diacritic-insensitive key used for duplicate detection. */
fun comparablePreferenceName(name: String): String =
    Normalizer.normalize(cleanPreferenceName(name), Normalizer.Form.NFD)
        .replace(CombiningMarks, "")
        .lowercase(Locale.ROOT)

/** Returns `null` if [raw] is valid, or the reason it cannot be added. */
fun validatePreferenceName(raw: String, existingNames: Collection<String>): PreferenceNameError? {
    val name = cleanPreferenceName(raw)
    val comparable = comparablePreferenceName(name)
    return when {
        name.isEmpty() -> PreferenceNameError.EMPTY
        name.length > MAX_PREFERENCE_NAME_LENGTH -> PreferenceNameError.TOO_LONG
        existingNames.any { comparablePreferenceName(it) == comparable } -> PreferenceNameError.DUPLICATE
        else -> null
    }
}
