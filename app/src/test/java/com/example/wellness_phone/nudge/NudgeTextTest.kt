package com.example.wellness_phone.nudge

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class NudgeTextTest {

    @Test
    fun minutesFollowRomanianNumberAgreement() {
        assertEquals("un minut", minutesText(1))
        assertEquals("5 minute", minutesText(5))
        assertEquals("19 minute", minutesText(19))
        assertEquals("20 de minute", minutesText(20))
        assertEquals("100 de minute", minutesText(100))
        assertEquals("105 minute", minutesText(105))
        assertEquals("120 de minute", minutesText(120))
    }

    @Test
    fun longSessionSaysAppAndMinutes() {
        assertEquals("Ai petrecut 24 de minute pe TikTok fără pauză.", longSessionText("TikTok", 24))
    }

    @Test
    fun overBudgetSaysTotalAndLimit() {
        assertEquals(
            "Azi ai petrecut 64 de minute pe aplicațiile alese, peste limita ta de 60 de minute.",
            overBudgetText(64, 60),
        )
    }

    @Test
    fun windDownAndRiskyHourShowClockTimes() {
        assertEquals(
            "E trecut de 22:30, ora la care ți-ai propus să încetinești.",
            windDownText(LocalTime.of(22, 30)),
        )
        assertEquals("De obicei, pe la 09:00 timpul pe aplicațiile alese se lungește.", riskyHourText(9))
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
