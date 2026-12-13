package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.RiskyWindow
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.DayOfWeek
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class WindDownTextTest {
    private val res = RuntimeEnvironment.getApplication().resources
    private val windDown = LocalTime.of(22, 30)
    private val grayAndQuiet = AppliedEffects(gray = true, quiet = true)
    private val window = RiskyWindow(DayOfWeek.MONDAY, 19, 21, 30.0)

    private fun text(decision: Decision, applied: AppliedEffects) =
        noticeFacts(decision, windDown, applied)?.let { windDownNoticeText(res, it) }

    @Test
    fun noneHasNoNotice() = assertNull(text(NO_DISPLAY_CHANGE, grayAndQuiet))

    @Test
    fun windDownSaysWhyAndEndsForTonight() {
        val text = text(Decision(DisplayState.WIND_DOWN), grayAndQuiet)!!
        assertTrue(text.body.startsWith("Your wind-down started at 22:30: "))
        assertTrue(text.body.contains("gray and notifications are quiet until 04:00"))
        assertEquals("Turn off for tonight", text.action)
    }

    @Test
    fun windDownWithNothingAppliedPostsNoNotice() {
        assertNull(text(Decision(DisplayState.WIND_DOWN), AppliedEffects.NOTHING))
    }

    @Test
    fun windDownOnlyGrayDoesNotClaimQuietNotifications() {
        val body = text(Decision(DisplayState.WIND_DOWN), AppliedEffects(gray = true, quiet = false))!!.body
        assertTrue(body.contains("the screen is gray until 04:00"))
        assertFalse(body.contains("quiet"))
    }

    @Test
    fun windDownOnlyQuietDoesNotClaimGray() {
        val body = text(Decision(DisplayState.WIND_DOWN), AppliedEffects(gray = false, quiet = true))!!.body
        assertTrue(body.contains("notifications are quiet"))
        assertFalse(body.contains("gray"))
    }

    @Test
    fun usualHoursSaysUntilWhenAndEndsNow() {
        val text = text(Decision(DisplayState.RISKY_HOUR, window), AppliedEffects(gray = true, quiet = false))!!
        assertTrue(text.body.contains("until 21:00"))
        assertEquals("Turn off now", text.action)
    }

    @Test
    fun usualHoursWithoutGrayPostsNoNotice() {
        assertNull(text(Decision(DisplayState.RISKY_HOUR, window), AppliedEffects(gray = false, quiet = true)))
    }

    @Test
    fun aRuleLeftOnSaysSoAndOffersDoNotDisturbAccess() {
        val text = windDownNoticeText(res, StillOn.WIND_DOWN_RULE)!!
        assertEquals("Wind-down is on in the phone's settings, so notifications are quiet now. Allow Do Not Disturb access so the app can turn it off.", text.body)
        assertEquals("Allow Do Not Disturb access", text.action)
    }

    @Test
    fun grayLeftOnPointsToColorCorrection() {
        val text = windDownNoticeText(res, StillOn.GRAYSCALE)!!
        assertTrue(text.body.contains("Color correction"))
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, stillOnFixIntent(StillOn.GRAYSCALE).action)
    }
}
