package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.RiskyWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

class WindDownTextTest {
    private val windDown = LocalTime.of(22, 30)

    @Test
    fun noneHasNoNotice() = assertNull(windDownNoticeText(NO_DISPLAY_CHANGE, windDown))

    @Test
    fun windDownSaysWhyAndEndsForTonight() {
        val text = windDownNoticeText(Decision(DisplayState.WIND_DOWN), windDown)!!
        assertTrue(text.body.contains("22:30"))
        assertEquals("Turn off for tonight", text.action)
    }

    @Test
    fun riskyHourSaysUntilWhenAndEndsNow() {
        val window = RiskyWindow(DayOfWeek.MONDAY, 19, 21, 30.0)
        val text = windDownNoticeText(Decision(DisplayState.RISKY_HOUR, window), windDown)!!
        assertTrue(text.body.contains("until 21:00"))
        assertEquals("Turn off now", text.action)
    }
}
