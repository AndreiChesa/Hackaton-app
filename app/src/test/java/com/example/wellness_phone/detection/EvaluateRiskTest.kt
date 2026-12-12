package com.example.wellness_phone.detection

import com.example.wellness_phone.detection.FlagReason.AFTER_WIND_DOWN
import com.example.wellness_phone.detection.FlagReason.LONG_SESSION
import com.example.wellness_phone.detection.FlagReason.OVER_BUDGET
import com.example.wellness_phone.detection.FlagReason.RISKY_HOUR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

class EvaluateRiskTest {

    private fun evaluate(
        now: Instant,
        vararg intervals: ForegroundInterval,
        windDown: LocalTime = LocalTime.of(22, 0),
        budget: Duration = Duration.ofHours(3),
        riskyWindows: List<RiskyWindow> = emptyList(),
        existingFlags: List<RiskFlag> = emptyList(),
    ): RiskFlag? = evaluateRisk(input(intervals, windDown, budget, riskyWindows, existingFlags), now, ZONE)

    private fun longSession(now: Instant, vararg intervals: ForegroundInterval, existingFlags: List<RiskFlag> = emptyList()) =
        longSessionFlag(input(intervals, LocalTime.of(22, 0), Duration.ofHours(3), emptyList(), existingFlags), now)

    private fun input(
        intervals: Array<out ForegroundInterval>,
        windDown: LocalTime,
        budget: Duration,
        riskyWindows: List<RiskyWindow>,
        existingFlags: List<RiskFlag>,
    ) = DetectionInput(
        intervals = intervals.toList(),
        tagged = setOf(APP_A, APP_B),
        windDown = windDown,
        dailyBudget = budget,
        riskyWindows = riskyWindows,
        existingFlags = existingFlags,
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
    fun budgetIsCrossedMidInterval() {
        val intervals = arrayOf(interval(APP_A, "09:00", "09:20"), interval(APP_B, "12:00", "12:15"))
        val budget = Duration.ofMinutes(30)

        val beforeCrossing = evaluate(at("12:09"), *intervals, budget = budget)
        val flag = evaluate(at("12:15"), *intervals, budget = budget)

        assertNull(beforeCrossing)
        assertEquals(RiskFlag(APP_B, at("12:15"), OVER_BUDGET), flag)
    }

    @Test
    fun zeroBudgetFlagsAnyTaggedUse() {
        val flag = evaluate(at("09:01"), interval(APP_A, "09:00", "09:01"), budget = Duration.ZERO)

        assertEquals(OVER_BUDGET, flag?.reason)
    }

    @Test
    fun budgetOnlyCountsUseSinceFour() {
        val flag = evaluate(
            at("04:15", day = 15),
            interval(APP_A, "03:40", "03:55", day = 15),
            interval(APP_A, "04:00", "04:15", day = 15),
            budget = Duration.ofMinutes(25),
        )

        assertNull(flag)
    }

    @Test
    fun overlappingReasonsGiveOneFlagInPriorityOrder() {
        val flag = evaluate(at("22:15"), interval(APP_A, "22:00", "22:15"), budget = Duration.ofMinutes(10))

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
        val flag = evaluate(at("10:20"), interval(APP_A, "10:00", "10:20"))

        assertEquals(RiskFlag(APP_A, at("10:20"), LONG_SESSION), flag)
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
    fun longSessionFlagsOnceInsideASession() {
        val first = longSession(at("10:20"), interval(APP_A, "10:00", "10:20"))
        val later = longSession(at("10:40"), interval(APP_A, "10:00", "10:40"), existingFlags = listOfNotNull(first))

        assertEquals(RiskFlag(APP_A, at("10:20"), LONG_SESSION), first)
        assertNull(later)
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
        assertNull(longSession(at("10:19"), interval(APP_A, "10:00", "10:19")))
    }

    @Test
    fun windDownFlagsAfterEarlierBudgetFlag() {
        val budgetFlag = RiskFlag(APP_A, at("15:00"), OVER_BUDGET)

        val flag = evaluate(
            at("23:00"),
            interval(APP_A, "14:00", "15:00"),
            interval(APP_A, "22:59", "23:00"),
            budget = Duration.ofMinutes(30),
            existingFlags = listOf(budgetFlag),
        )

        assertEquals(RiskFlag(APP_A, at("23:00"), AFTER_WIND_DOWN), flag)
    }

    @Test
    fun activeReasonIsReportedEvenAfterAnEarlierFlag() {
        val budgetFlag = RiskFlag(APP_A, at("15:00"), OVER_BUDGET)

        val flag = evaluate(
            at("18:00"),
            interval(APP_A, "14:00", "15:00"),
            interval(APP_A, "17:59", "18:00"),
            budget = Duration.ofMinutes(30),
            existingFlags = listOf(budgetFlag),
        )

        assertEquals(RiskFlag(APP_A, at("18:00"), OVER_BUDGET), flag)
    }
}
