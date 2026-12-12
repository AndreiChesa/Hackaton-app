package com.example.wellness_phone.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreferenceNamesTest {

    private val existing = listOf("Sport", "Citit", "Natură", "Plimbare", "Relaxare")

    @Test
    fun `new unique name is valid`() {
        assertNull(validatePreferenceName("Yoga", existing))
    }

    @Test
    fun `empty name is rejected`() {
        assertEquals(PreferenceNameError.EMPTY, validatePreferenceName("", existing))
    }

    @Test
    fun `whitespace only name is rejected`() {
        assertEquals(PreferenceNameError.EMPTY, validatePreferenceName("   \t ", existing))
    }

    @Test
    fun `duplicate is detected regardless of case and spaces`() {
        assertEquals(PreferenceNameError.DUPLICATE, validatePreferenceName("  sPORT ", existing))
    }

    @Test
    fun `duplicate is detected without diacritics`() {
        assertEquals(PreferenceNameError.DUPLICATE, validatePreferenceName("natura", existing))
        assertEquals(PreferenceNameError.DUPLICATE, validatePreferenceName("Înot", listOf("inot")))
        assertEquals(PreferenceNameError.DUPLICATE, validatePreferenceName("stiinta", listOf("Știință")))
    }

    @Test
    fun `name longer than the limit is rejected`() {
        assertEquals(PreferenceNameError.TOO_LONG, validatePreferenceName("a".repeat(MAX_PREFERENCE_NAME_LENGTH + 1), existing))
        assertNull(validatePreferenceName("a".repeat(MAX_PREFERENCE_NAME_LENGTH), existing))
    }

    @Test
    fun `spaces are trimmed and collapsed`() {
        assertEquals("Box tailandez", cleanPreferenceName("  Box    tailandez "))
    }

    @Test
    fun `empty list accepts any non blank name`() {
        assertNull(validatePreferenceName("Sport", emptyList()))
    }
}
