package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

class WindDownDecisionTest {
    private val windDown = LocalTime.of(22, 30)
    private val allOn = WindDownSettings(windDownEnabled = true, riskyGrayscaleEnabled = true)

    // The 14th is a Monday: 19:00-21:00 risky, and 23:00-24:00 overlapping the wind-down.
    private val evening = RiskyWindow(DayOfWeek.MONDAY, 19, 21, 30.0)
    private val lateNight = RiskyWindow(DayOfWeek.MONDAY, 23, 24, 30.0)

    private fun decide(
        now: Instant,
        windows: List<RiskyWindow> = listOf(evening),
        settings: WindDownSettings = allOn,
        marks: EndMarks = EndMarks(),
    ) = decideDisplayState(now, ZONE, windDown, windows, settings, marks).state

    @Test
    fun beforeWindDownOutsideWindowsIsNone() = assertEquals(DisplayState.NONE, decide(at("22:29")))

    @Test
    fun atWindDownTimeIsWindDown() = assertEquals(DisplayState.WIND_DOWN, decide(at("22:30")))

    @Test
    fun windDownContinuesAcrossMidnight() = assertEquals(DisplayState.WIND_DOWN, decide(at("02:00", day = 15)))

    @Test
    fun windDownEndsAt4() = assertEquals(DisplayState.NONE, decide(at("04:00", day = 15)))

    @Test
    fun insideRiskyWindowIsRiskyHour() = assertEquals(DisplayState.RISKY_HOUR, decide(at("19:30")))

    @Test
    fun afterRiskyWindowIsNone() = assertEquals(DisplayState.NONE, decide(at("21:00")))

    @Test
    fun windDownWinsOverRiskyWindow() =
        assertEquals(DisplayState.WIND_DOWN, decide(at("23:15"), windows = listOf(lateNight)))

    @Test
    fun windDownSwitchOffLeavesRiskyGrayscale() = assertEquals(
        DisplayState.RISKY_HOUR,
        decide(at("23:15"), windows = listOf(lateNight), settings = allOn.copy(windDownEnabled = false)),
    )

    @Test
    fun windDownSwitchOffIsNoneAtNight() =
        assertEquals(DisplayState.NONE, decide(at("23:00"), settings = allOn.copy(windDownEnabled = false)))

    @Test
    fun riskySwitchOffIsNoneInWindow() =
        assertEquals(DisplayState.NONE, decide(at("19:30"), settings = allOn.copy(riskyGrayscaleEnabled = false)))

    @Test
    fun endedTonightStaysOffUntil4EvenInRiskyWindow() {
        val marks = EndMarks(nightEndedFor = at("04:00"))
        assertEquals(DisplayState.NONE, decide(at("23:15"), windows = listOf(lateNight), marks = marks))
        assertEquals(DisplayState.NONE, decide(at("01:00", day = 15), marks = marks))
    }

    @Test
    fun endedTonightResetsNextUsageDay() {
        val marks = EndMarks(nightEndedFor = at("04:00"))
        assertEquals(DisplayState.WIND_DOWN, decide(at("22:30", day = 15), marks = marks))
    }

    @Test
    fun endedWindowStaysOffForThatWindowOnly() {
        val marks = EndMarks(windowEndedAt = at("19:00"))
        assertEquals(DisplayState.NONE, decide(at("20:30"), marks = marks))
        assertEquals(DisplayState.RISKY_HOUR, decide(at("19:30", day = 21), marks = marks))
    }

    @Test
    fun endsAfterNowAreForgottenAndEarlierOnesKept() {
        val marks = EndMarks(nightEndedFor = at("04:00", day = 21), windowEndedAt = at("19:00"), forcedOn = true)

        assertEquals(EndMarks(windowEndedAt = at("19:00"), forcedOn = true), marks.withoutEndsAfter(at("20:00")))
    }

    @Test
    fun forcedOnIsWindDownAtAnyTime() =
        assertEquals(DisplayState.WIND_DOWN, decide(at("15:00"), marks = EndMarks(forcedOn = true)))

    @Test
    fun riskyDecisionCarriesWindowStart() {
        val decision = decideDisplayState(at("19:30"), ZONE, windDown, listOf(evening), allOn, EndMarks())
        assertEquals(at("19:00"), decision.windowStart)
    }
}
