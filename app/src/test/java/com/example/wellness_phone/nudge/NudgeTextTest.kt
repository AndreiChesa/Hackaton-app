package com.example.wellness_phone.nudge

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class NudgeTextTest {
    private val res = RuntimeEnvironment.getApplication().resources

    @Test
    fun longSessionSaysAppAndMinutes() {
        assertEquals("You've spent 24 minutes on TikTok without a break.", longSessionText(res, "TikTok", 24))
    }

    @Test
    fun longSessionPluralisesOneMinute() {
        assertEquals("You've spent 1 minute on TikTok without a break.", longSessionText(res, "TikTok", 1))
    }

    @Test
    fun windDownAndRiskyHourShowClockTimes() {
        assertEquals(
            "It's past 22:30, the time you planned to start slowing down.",
            windDownText(res, LocalTime.of(22, 30)),
        )
        assertEquals("Around 09:00, time on your chosen apps usually stretches out.", riskyHourText(res, 9))
    }

    @Test
    fun openedNamesTheApp() {
        assertEquals("You opened TikTok. Take a moment to choose what you want to do.", openedText(res, "TikTok"))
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
        val headlines = (0L until 6L).map { nudgeHeadline(res, it) }

        assertEquals(3, headlines.toSet().size)
        assertEquals(headlines[0], headlines[3])
    }
}
