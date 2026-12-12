package com.example.wellness_phone.detection

import com.example.wellness_phone.detection.FlagReason.AFTER_WIND_DOWN
import com.example.wellness_phone.detection.FlagReason.LONG_SESSION
import com.example.wellness_phone.detection.FlagReason.RISKY_HOUR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

class EvaluateRiskTest {

    private fun evaluate(
        now: Instant,
        vararg intervals: ForegroundInterval,
        windDown: LocalTime? = LocalTime.of(22, 0),
        riskyWindows: List<RiskyWindow> = emptyList(),
        existingFlags: List<RiskFlag> = emptyList(),
    ): RiskFlag? = evaluateRisk(input(intervals, windDown, riskyWindows, existingFlags), now, ZONE)

    private fun longSession(
        now: Instant,
        vararg intervals: ForegroundInterval,
        existingFlags: List<RiskFlag> = emptyList(),
        openedAnywayAt: Instant? = null,
    ) = longSessionFlag(input(intervals, LocalTime.of(22, 0), emptyList(), existingFlags, openedAnywayAt), now)

    private fun input(
        intervals: Array<out ForegroundInterval>,
        windDown: LocalTime?,
        riskyWindows: List<RiskyWindow>,
        existingFlags: List<RiskFlag>,
        openedAnywayAt: Instant? = null,
    ) = DetectionInput(
        intervals = intervals.toList(),
        tagged = setOf(APP_A, APP_B),
        windDown = windDown,
        riskyWindows = riskyWindows,
        existingFlags = existingFlags,
        openedAnywayAt = openedAnywayAt,
    )

    @Test
    fun untaggedForegroundAppIsNeverFlagged() {
        assertNull(evaluate(at("22:30"), interval(UNTAGGED, "22:00", "22:30")))
    }

    @Test
    fun taggedUseWithNoReasonIsNotFlagged() {
        assertNull(evaluate(at("10:05"), interval(APP_A, "10:00", "10:05")))
    }

    @Test
    fun useAfterWindDownIsFlagged() {
        val flag = evaluate(at("22:01"), interval(APP_A, "21:58", "22:01"))

        assertEquals(RiskFlag(APP_A, at("22:01"), AFTER_WIND_DOWN), flag)
    }

    @Test
    fun windDownStaysActiveAfterMidnight() {
        val flag = evaluate(at("00:30", day = 15), interval(APP_A, "00:25", "00:30", day = 15))

        assertEquals(AFTER_WIND_DOWN, flag?.reason)
    }

    @Test
    fun windDownWindowResetsAtFour() {
        val earlierFlag = RiskFlag(APP_A, at("22:01"), AFTER_WIND_DOWN)

        val morning = evaluate(
            at("04:05", day = 15),
            interval(APP_A, "04:00", "04:05", day = 15),
            existingFlags = listOf(earlierFlag),
        )
        val nextEvening = evaluate(
            at("22:05", day = 15),
            interval(APP_A, "22:00", "22:05", day = 15),
            existingFlags = listOf(earlierFlag),
        )

        assertNull(morning)
        assertEquals(RiskFlag(APP_A, at("22:05", day = 15), AFTER_WIND_DOWN), nextEvening)
    }

    @Test
    fun windDownAfterMidnightFlagsOnlyOnceItPasses() {
        val windDown = LocalTime.of(0, 30)

        val before = evaluate(at("00:29", day = 15), interval(APP_A, "00:25", "00:29", day = 15), windDown = windDown)
        val after = evaluate(at("00:31", day = 15), interval(APP_A, "00:25", "00:31", day = 15), windDown = windDown)

        assertNull(before)
        assertEquals(AFTER_WIND_DOWN, after?.reason)
    }

    @Test
    fun switchedOffWindDownIsNoReason() {
        assertNull(evaluate(at("22:30"), interval(APP_A, "22:29", "22:30"), windDown = null))
    }

    @Test
    fun muchShortUseInADayIsNoReasonOnItsOwn() {
        // The daily budget was cut (issue #1): about an hour of short sessions is not flagged.
        val shortSessions = arrayOf(
            interval(APP_A, "09:00", "09:14"),
            interval(APP_B, "10:00", "10:14"),
            interval(APP_A, "11:00", "11:14"),
            interval(APP_B, "12:00", "12:14"),
        )

        assertNull(evaluate(at("12:14"), *shortSessions))
    }

    @Test
    fun overlappingReasonsGiveOneFlagInPriorityOrder() {
        val mondayTen = listOf(RiskyWindow(DayOfWeek.MONDAY, 22, 23, peakMinutes = 30.0))
        val flag = evaluate(at("22:15"), interval(APP_A, "22:00", "22:15"), riskyWindows = mondayTen)

        assertEquals(AFTER_WIND_DOWN, flag?.reason)
    }

    @Test
    fun secondTaggedAppGetsItsOwnFlag() {
        val flag = evaluate(
            at("22:06"),
            interval(APP_A, "22:00", "22:05"),
            interval(APP_B, "22:05", "22:06"),
            existingFlags = listOf(RiskFlag(APP_A, at("22:01"), AFTER_WIND_DOWN)),
        )

        assertEquals(RiskFlag(APP_B, at("22:06"), AFTER_WIND_DOWN), flag)
    }

    @Test
    fun longSessionIsFlagged() {
        val flag = evaluate(at("10:15"), interval(APP_A, "10:00", "10:15"))

        assertEquals(RiskFlag(APP_A, at("10:15"), LONG_SESSION), flag)
    }

    @Test
    fun longSessionAfterRiskyHourFlagsAgain() {
        val mondayNine = listOf(RiskyWindow(DayOfWeek.MONDAY, 21, 22, peakMinutes = 30.0))
        val windDown = LocalTime.of(23, 0)

        val inWindow = evaluate(
            at("21:01"), interval(APP_A, "21:00", "21:01"),
            windDown = windDown, riskyWindows = mondayNine,
        )
        val afterWindow = evaluate(
            at("22:10"), interval(APP_A, "21:00", "22:10"),
            windDown = windDown, riskyWindows = mondayNine, existingFlags = listOfNotNull(inWindow),
        )

        assertEquals(RiskFlag(APP_A, at("21:01"), RISKY_HOUR), inWindow)
        assertEquals(RiskFlag(APP_A, at("22:10"), LONG_SESSION), afterWindow)
    }

    @Test
    fun longSessionFlagsOnceUntilTheNextOpenAnyway() {
        val first = longSession(at("10:15"), interval(APP_A, "10:00", "10:15"))
        val later = longSession(at("10:40"), interval(APP_A, "10:00", "10:40"), existingFlags = listOfNotNull(first))

        assertEquals(RiskFlag(APP_A, at("10:15"), LONG_SESSION), first)
        assertNull(later)
    }

    @Test
    fun longSessionCountsFromOpenAnyway() {
        val tooSoon = longSession(at("10:24"), interval(APP_A, "10:00", "10:24"), openedAnywayAt = at("10:10"))
        val flag = longSession(at("10:25"), interval(APP_A, "10:00", "10:25"), openedAnywayAt = at("10:10"))

        assertNull(tooSoon)
        assertEquals(RiskFlag(APP_A, at("10:25"), LONG_SESSION), flag)
    }

    @Test
    fun longSessionComesBackFifteenMinutesAfterOpenAnywayOnItsPause() {
        val first = RiskFlag(APP_A, at("10:15"), LONG_SESSION)

        val tooSoon = longSession(
            at("10:29"), interval(APP_A, "10:00", "10:29"),
            existingFlags = listOf(first), openedAnywayAt = first.at,
        )
        val again = longSession(
            at("10:30"), interval(APP_A, "10:00", "10:30"),
            existingFlags = listOf(first), openedAnywayAt = first.at,
        )

        assertNull(tooSoon)
        assertEquals(RiskFlag(APP_A, at("10:30"), LONG_SESSION), again)
    }

    @Test
    fun openAnywayBeforeTheSessionDoesNotCount() {
        val flag = longSession(
            at("11:15"),
            interval(APP_A, "10:00", "10:05"),
            interval(APP_A, "11:00", "11:15"),
            openedAnywayAt = at("10:00"),
        )

        assertEquals(RiskFlag(APP_A, at("11:15"), LONG_SESSION), flag)
    }

    @Test
    fun longSessionFlagsAgainInANewSession() {
        val earlier = RiskFlag(APP_A, at("10:20"), LONG_SESSION)

        val flag = longSession(
            at("11:25"),
            interval(APP_A, "10:00", "10:30"),
            interval(APP_A, "11:00", "11:25"),
            existingFlags = listOf(earlier),
        )

        assertEquals(RiskFlag(APP_A, at("11:25"), LONG_SESSION), flag)
    }

    @Test
    fun shortSessionHasNoLongSessionFlag() {
        assertNull(longSession(at("10:14"), interval(APP_A, "10:00", "10:14")))
    }

    @Test
    fun windDownFlagsAfterEarlierLongSessionFlag() {
        val sessionFlag = RiskFlag(APP_A, at("14:20"), LONG_SESSION)

        val flag = evaluate(
            at("23:00"),
            interval(APP_A, "14:00", "15:00"),
            interval(APP_A, "22:59", "23:00"),
            existingFlags = listOf(sessionFlag),
        )

        assertEquals(RiskFlag(APP_A, at("23:00"), AFTER_WIND_DOWN), flag)
    }

    @Test
    fun activeReasonIsReportedEvenAfterAnEarlierFlag() {
        val mondaySix = listOf(RiskyWindow(DayOfWeek.MONDAY, 18, 19, peakMinutes = 30.0))
        val earlierFlag = RiskFlag(APP_A, at("18:01"), RISKY_HOUR)

        val flag = evaluate(
            at("18:30"),
            interval(APP_A, "18:00", "18:02"),
            interval(APP_A, "18:29", "18:30"),
            riskyWindows = mondaySix,
            existingFlags = listOf(earlierFlag),
        )

        assertEquals(RiskFlag(APP_A, at("18:30"), RISKY_HOUR), flag)
    }
}
