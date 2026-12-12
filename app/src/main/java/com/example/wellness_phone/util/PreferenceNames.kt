package com.example.wellness_phone.util

import java.text.Normalizer
import java.util.Locale

const val MAX_PREFERENCE_NAME_LENGTH = 30

enum class PreferenceNameError { EMPTY, TOO_LONG, DUPLICATE }

private val Whitespace = Regex("""\s+""")
private val CombiningMarks = Regex("""\p{Mn}+""")

/** Fără spații la capete și fără spații multiple: „  Box   tailandez ” → „Box tailandez”. */
fun cleanPreferenceName(raw: String): String = raw.trim().replace(Whitespace, " ")

/** Forma folosită la comparare: fără majuscule și fără diacritice, ca „natura” să fie duplicat pentru „Natură”. */
fun comparablePreferenceName(name: String): String =
    Normalizer.normalize(cleanPreferenceName(name), Normalizer.Form.NFD)
        .replace(CombiningMarks, "")
        .lowercase(Locale.ROOT)

/** `null` dacă numele poate fi adăugat; altfel motivul pentru care nu poate. */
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
