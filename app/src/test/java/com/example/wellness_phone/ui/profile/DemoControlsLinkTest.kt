package com.example.wellness_phone.ui.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DemoControlsLinkTest {

    @Test
    fun withoutAPageThatAnswersHoldingTheVersionDoesNothing() {
        assertNull(demoControlsIntent("com.example.wellness_phone") { false })
    }

    @Test
    fun theIntentStaysInsideTheApp() {
        val intent = demoControlsIntent("com.example.wellness_phone") { true }

        assertEquals(DEMO_CONTROLS_ACTION, intent?.action)
        assertEquals("com.example.wellness_phone", intent?.`package`)
    }
}
