package com.example.wellness_phone.nudge

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class NudgeTextTest {

    @Test
    fun minutesArePluralisedInEnglish() {
        assertEquals("1 minute", minutesText(1))
        assertEquals("5 minutes", minutesText(5))
        assertEquals("19 minutes", minutesText(19))
        assertEquals("20 minutes", minutesText(20))
        assertEquals("100 minutes", minutesText(100))
        assertEquals("105 minutes", minutesText(105))
        assertEquals("120 minutes", minutesText(120))
    }

    @Test
    fun longSessionSaysAppAndMinutes() {
        assertEquals("You've spent 24 minutes on TikTok without a break.", longSessionText("TikTok", 24))
    }

    @Test
    fun overBudgetSaysTotalAndLimit() {
        assertEquals(
            "Today you've spent 64 minutes on your chosen apps, over your limit of 60 minutes.",
            overBudgetText(64, 60),
        )
    }

    @Test
    fun windDownAndRiskyHourShowClockTimes() {
        assertEquals(
            "It's past 22:30, the time you planned to start slowing down.",
            windDownText(LocalTime.of(22, 30)),
        )
        assertEquals("Around 09:00, time on your chosen apps usually stretches out.", riskyHourText(9))
    }

    @Test
    fun pickTaskRotatesAndHandlesNoTasks() {
        val tasks = listOf(NudgeTask("a", 5), NudgeTask("b", 5))
        assertEquals("b", pickTask(tasks, 1)?.title)
        assertEquals("a", pickTask(tasks, 2)?.title)
        assertEquals(null, pickTask(emptyList(), 1))
    }

    @Test
    fun headlineRotatesBetweenThreeVariants() {
        val headlines = (0L until 6L).map { nudgeHeadline(it) }

        assertEquals(3, headlines.toSet().size)
        assertEquals(headlines[0], headlines[3])
    }
}
