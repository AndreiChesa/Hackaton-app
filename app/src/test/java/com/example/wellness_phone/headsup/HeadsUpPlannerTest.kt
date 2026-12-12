package com.example.wellness_phone.headsup

import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.DayOfWeek

@RunWith(RobolectricTestRunner::class)
class HeadsUpPlannerTest {
    private val res = RuntimeEnvironment.getApplication().resources
    private val mondayEvening = RiskyWindow(DayOfWeek.MONDAY, 21, 22, peakMinutes = 34.0)
    private val windows = listOf(mondayEvening)

    @Test
    fun dueExactlyAtLeadTime() {
        assertEquals(at("21:00"), dueHeadsUp(windows, at("20:50"), ZONE, emptySet())?.start)
    }

    @Test
    fun notDueBeforeLeadTime() {
        assertNull(dueHeadsUp(windows, at("20:49"), ZONE, emptySet()))
    }

    @Test
    fun notDueOnceTheWindowHasStarted() {
        // The next start is a week away, so a check inside the window does not fire.
        assertNull(dueHeadsUp(windows, at("21:05"), ZONE, emptySet()))
    }

    @Test
    fun notDueOnAnotherDay() {
        assertNull(dueHeadsUp(windows, at("20:55", day = 15), ZONE, emptySet()))
    }

    @Test
    fun handledWindowIsSkipped() {
        val handled = setOf(at("21:00").toEpochMilli())
        assertNull(dueHeadsUp(windows, at("20:55"), ZONE, handled))
    }

    @Test
    fun copyNamesRoundedMinutesAndHours() {
        assertEquals(
            "You usually spend about 35 min on your chosen apps between 21:00 and 22:00.",
            headsUpText(res, mondayEvening),
        )
    }

    @Test
    fun copyWrapsMidnight() {
        val late = RiskyWindow(DayOfWeek.FRIDAY, 22, 24, peakMinutes = 41.0)
        assertEquals("You usually spend about 40 min on your chosen apps between 22:00 and 00:00.", headsUpText(res, late))
    }
}
