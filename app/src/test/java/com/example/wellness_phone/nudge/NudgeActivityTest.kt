package com.example.wellness_phone.nudge

import android.os.PowerManager
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.detection.FlagReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.Duration

private const val CHROME = "com.android.chrome"

@RunWith(RobolectricTestRunner::class)
class NudgeActivityTest {

    private val app = RuntimeEnvironment.getApplication()
    private val first = Nudge(1, CHROME, FlagReason.OPENED, "You opened Chrome.")

    private fun showPause(nudge: Nudge) =
        Robolectric.buildActivity(NudgeActivity::class.java, NudgeActivity.intent(app, nudge)).setup()

    private fun secondsFromNow(seconds: Long) = app.appContainer.clock.instant().plus(Duration.ofSeconds(seconds))

    @Test
    fun theNudgeTravelsWithTheIntent() {
        assertEquals(first, nudgeFrom(NudgeActivity.intent(app, first)))
    }

    @Test
    fun onlyAPauseThatStopsShowingOnAnOnScreenCountsAsLeft() {
        assertTrue(leftWithoutChoosing(finishing = false, changingConfigurations = false, screenOn = true))
        assertFalse(leftWithoutChoosing(finishing = true, changingConfigurations = false, screenOn = true))
        assertFalse(leftWithoutChoosing(finishing = false, changingConfigurations = true, screenOn = true))
        assertFalse(leftWithoutChoosing(finishing = false, changingConfigurations = false, screenOn = false))
    }

    @Test
    fun leavingWithHomeClosesThePauseAndTheNextOpenPausesAgain() {
        val pause = showPause(first)
        app.appContainer.appOpens.isNewOpen(CHROME, secondsFromNow(0))

        pause.pause().stop()

        assertTrue(pause.get().isFinishing)
        assertTrue(app.appContainer.appOpens.isNewOpen(CHROME, secondsFromNow(5)))
    }

    @Test
    fun turningTheScreenOffKeepsThePause() {
        val pause = showPause(first)
        shadowOf(app.getSystemService(PowerManager::class.java)).setIsInteractive(false)

        pause.pause().stop()

        assertFalse(pause.get().isFinishing)
    }

    @Test
    fun aNewerPauseReplacesTheOneShowing() {
        val pause = showPause(first)
        val second = Nudge(2, CHROME, FlagReason.LONG_SESSION, "You've spent 20 minutes on Chrome.")

        pause.newIntent(NudgeActivity.intent(app, second))

        assertEquals(second, nudgeFrom(pause.get().intent))
    }
}
