package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.nudge.DefaultNudgeSettings
import com.example.wellness_phone.nudge.NudgeSettingsSource
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime

internal val USER_COLOR_CORRECTION = GrayscaleValues(enabled = 1, mode = 12)
internal val USER_OFF = GrayscaleValues(enabled = 0, mode = 12)

internal class FakeGrayscale(var values: GrayscaleValues, var writable: Boolean = true) : GrayscaleSetting {
    var writes = 0
    override fun canWrite() = writable
    override fun read() = values
    override fun write(values: GrayscaleValues): Boolean {
        if (!writable) return false
        writes++
        this.values = values
        return true
    }
}

// Like the system: without access a rule stays in the state it was last switched to.
internal class FakeDnd(var access: Boolean = true) : DndRules {
    val applied = mutableListOf<DisplayState>()
    var active = DisplayState.NONE
    override fun hasAccess() = access
    override fun activate(state: DisplayState): DisplayState {
        applied += state
        if (access) active = state
        return active
    }
}

internal class FakeMemory : WindDownMemory {
    override var marks = EndMarks()
    override var savedGrayscale: GrayscaleValues? = null
}

class WindDownControllerTest {
    private val clock = MovableClock(Clock.fixed(at("12:00"), ZONE))
    private val memory = FakeMemory()
    private val dnd = FakeDnd()
    private val notices = mutableListOf<NoticeContent?>()
    private val evening = RiskyWindow(DayOfWeek.MONDAY, 19, 21, 30.0)

    private var windDown = LocalTime.of(22, 30)
    private val nudgeSettings = object : NudgeSettingsSource {
        override suspend fun current() = DefaultNudgeSettings.current().copy(windDown = windDown)
    }

    private fun controller(
        grayscale: GrayscaleSetting,
        settings: WindDownSettings = WindDownSettings(windDownEnabled = true, riskyGrayscaleEnabled = true),
    ) = WindDownController(
        clock, nudgeSettings, { settings }, { listOf(evening) }, memory, grayscale, dnd,
    ) { notices += it }

    private fun moveTo(time: Instant) = clock.setTo(time)

    @Test
    fun turnsGrayAndRestoresUserValues() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF)
        val controller = controller(grayscale)
        moveTo(at("22:30"))
        controller.update()
        assertEquals(GRAYSCALE_ON, grayscale.values)
        moveTo(at("04:00", day = 15))
        controller.update()
        assertEquals(USER_OFF, grayscale.values)
        assertNull(memory.savedGrayscale)
    }

    // A bedtime of 12:00 picked at 12:00 in Profile: wind-down from 11:00 starts on the next pass, without waiting.
    @Test
    fun middayBedtimeTakesEffectAtOnceAndEndsWhenSetBack() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF)
        val controller = controller(grayscale)
        controller.update()
        assertEquals(DisplayState.NONE, controller.state.value)

        windDown = LocalTime.of(11, 0)
        controller.update()
        assertEquals(DisplayState.WIND_DOWN, controller.state.value)
        assertEquals(DisplayState.WIND_DOWN, dnd.active)
        assertEquals(GRAYSCALE_ON, grayscale.values)

        windDown = LocalTime.of(22, 30)
        controller.update()
        assertEquals(DisplayState.NONE, dnd.active)
        assertEquals(USER_OFF, grayscale.values)
    }

    @Test
    fun turnOffForTonightAtMiddayHoldsUntilFourAndNotTomorrow() = runBlocking {
        windDown = LocalTime.of(11, 0)
        val controller = controller(FakeGrayscale(USER_OFF))
        controller.update()

        controller.endNow()
        moveTo(at("03:59", day = 15))
        controller.update()
        assertEquals(DisplayState.NONE, controller.state.value)

        moveTo(at("11:00", day = 15))
        controller.update()
        assertEquals(DisplayState.WIND_DOWN, controller.state.value)
    }

    @Test
    fun keepsColorCorrectionTheUserHadOn() = runBlocking {
        val grayscale = FakeGrayscale(USER_COLOR_CORRECTION)
        val controller = controller(grayscale)
        moveTo(at("22:30"))
        controller.update()
        controller.restore()
        assertEquals(USER_COLOR_CORRECTION, grayscale.values)
    }

    @Test
    fun repeatedUpdatesAreIdempotent() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF)
        val controller = controller(grayscale)
        moveTo(at("22:30"))
        repeat(3) { controller.update() }
        assertEquals(1, grayscale.writes)
        assertEquals(listOf(DisplayState.WIND_DOWN), dnd.applied)
        assertEquals(1, notices.size)
    }

    @Test
    fun grayscaleTheUserTurnedOffMidWayIsNotForcedBack() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF)
        val controller = controller(grayscale)
        moveTo(at("22:30"))
        controller.update()
        grayscale.values = USER_OFF
        controller.update()
        assertEquals(USER_OFF, grayscale.values)
    }

    @Test
    fun restoreAfterRestartUsesRememberedValues() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF)
        moveTo(at("22:30"))
        controller(grayscale).update()
        controller(grayscale).restore()
        assertEquals(USER_OFF, grayscale.values)
    }

    @Test
    fun withoutPermissionNothingIsWrittenAndDndStillApplies() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF, writable = false)
        moveTo(at("22:30"))
        controller(grayscale).update()
        assertEquals(0, grayscale.writes)
        assertNull(memory.savedGrayscale)
        assertEquals(listOf(DisplayState.WIND_DOWN), dnd.applied)
    }

    @Test
    fun endNowEndsWindDownForTonight() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF)
        val controller = controller(grayscale)
        moveTo(at("22:30"))
        controller.update()
        moveTo(at("23:00"))
        controller.endNow()
        assertEquals(DisplayState.NONE, controller.state.value)
        assertEquals(USER_OFF, grayscale.values)
        assertNull(notices.last())
        moveTo(at("23:30"))
        controller.update()
        assertEquals(DisplayState.NONE, controller.state.value)
    }

    @Test
    fun endNowEndsOnlyTheCurrentRiskyWindow() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF))
        moveTo(at("19:30"))
        controller.update()
        assertEquals(DisplayState.RISKY_HOUR, controller.state.value)
        controller.endNow()
        assertEquals(DisplayState.NONE, controller.state.value)
        moveTo(at("19:30", day = 21))
        controller.update()
        assertEquals(DisplayState.RISKY_HOUR, controller.state.value)
    }

    @Test
    fun endsMadeOnAClockMovedAheadAreForgottenBackOnRealTime() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF))
        moveTo(at("19:30", day = 21))
        controller.update()
        controller.endNow()

        controller.forgetEndsAfter(at("12:00"))
        controller.update()

        assertEquals(DisplayState.RISKY_HOUR, controller.state.value)
    }

    // A force-stop drops the moved clock but the stored tap stays; the new process starts on real time.
    @Test
    fun aRestartOnRealTimeForgetsEndsTappedOnTheMovedClock() = runBlocking {
        moveTo(at("19:30", day = 21))
        controller(FakeGrayscale(USER_OFF)).endNow()
        clock.reset()

        val restarted = controller(FakeGrayscale(USER_OFF))
        restarted.forgetEndsAfter(clock.instant())
        moveTo(at("19:30", day = 21))
        restarted.update()

        assertEquals(DisplayState.RISKY_HOUR, restarted.state.value)
    }

    @Test
    fun restoreTurnsOffDndAndNotice() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF))
        moveTo(at("22:30"))
        controller.update()
        controller.restore()
        assertEquals(listOf(DisplayState.WIND_DOWN, DisplayState.NONE), dnd.applied)
        assertNull(notices.last())
    }

    @Test
    fun switchesOffKeepTheScreenInColor() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF)
        val controller = controller(grayscale, WindDownSettings(windDownEnabled = false, riskyGrayscaleEnabled = false))
        moveTo(at("19:30"))
        controller.update()
        moveTo(at("22:30"))
        controller.update()
        assertEquals(DisplayState.NONE, controller.state.value)
        assertEquals(USER_OFF, grayscale.values)
    }

    @Test
    fun noGrayscaleAndNoDndAccessPostsNoNotice() = runBlocking {
        dnd.access = false
        moveTo(at("22:30"))
        controller(FakeGrayscale(USER_OFF, writable = false)).update()
        assertNull(notices.single())
    }

    @Test
    fun grayscaleWithoutDndAccessIsToldAsGrayOnly() = runBlocking {
        dnd.access = false
        moveTo(at("22:30"))
        controller(FakeGrayscale(USER_OFF)).update()
        assertEquals(AppliedEffects(gray = true, quiet = false), (notices.single() as NoticeFacts).applied)
    }

    @Test
    fun dndWithoutGrayscaleIsToldAsGrayAndQuiet() = runBlocking {
        moveTo(at("22:30"))
        controller(FakeGrayscale(USER_OFF, writable = false)).update()
        assertEquals(AppliedEffects(gray = true, quiet = true), (notices.single() as NoticeFacts).applied)
    }

    @Test
    fun ruleLeftOnWhenAccessIsTakenIsToldAndSwitchedOffOnceAccessIsBack() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF, writable = false))
        moveTo(at("22:30"))
        controller.update()
        dnd.access = false
        controller.endNow()
        assertEquals(DisplayState.WIND_DOWN, dnd.active)
        assertEquals(StillOn.WIND_DOWN_RULE, controller.stillOn.value)
        assertEquals(StillOn.WIND_DOWN_RULE, notices.last())
        dnd.access = true
        controller.update()
        assertEquals(DisplayState.NONE, dnd.active)
        assertNull(controller.stillOn.value)
        assertNull(notices.last())
    }

    // The phone is still quiet, so the notice and Profile say so before any turn-off attempt.
    @Test
    fun accessTakenDuringWindDownIsToldAtTheNextPass() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF, writable = false))
        moveTo(at("22:30"))
        controller.update()
        dnd.access = false

        controller.update()

        assertEquals(DisplayState.WIND_DOWN, dnd.active)
        assertEquals(StillOn.WIND_DOWN_RULE, controller.stillOn.value)
        assertEquals(StillOn.WIND_DOWN_RULE, notices.last())
    }

    @Test
    fun withoutAccessAndNoRuleOnNothingIsReportedLeftOn() = runBlocking {
        dnd.access = false
        val controller = controller(FakeGrayscale(USER_OFF))
        moveTo(at("22:30"))
        controller.update()
        assertNull(controller.stillOn.value)
    }

    @Test
    fun turningOffAlwaysTriesTheRulesEvenWithoutAccess() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF))
        moveTo(at("22:30"))
        controller.update()
        dnd.access = false
        controller.endNow()
        assertEquals(DisplayState.NONE, dnd.applied.last())
    }

    @Test
    fun ruleLeftOnIsTriedAgainOnEveryPass() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF))
        moveTo(at("22:30"))
        controller.update()
        dnd.access = false
        controller.endNow()
        val tries = dnd.applied.size
        controller.update()
        assertEquals(tries + 1, dnd.applied.size)
    }

    @Test
    fun checkNowSwitchesTheRulesAgainWhenNothingChanged() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF))
        moveTo(at("22:30"))
        controller.update()
        controller.checkNow()
        assertEquals(listOf(DisplayState.WIND_DOWN, DisplayState.WIND_DOWN), dnd.applied)
    }

    @Test
    fun accessGrantedMidWindDownSwitchesTheRuleOnAtTheNextPass() = runBlocking {
        dnd.access = false
        val controller = controller(FakeGrayscale(USER_OFF, writable = false))
        moveTo(at("22:30"))
        controller.update()
        dnd.access = true
        controller.update()
        assertEquals(DisplayState.WIND_DOWN, dnd.active)
        assertEquals(AppliedEffects(gray = true, quiet = true), (notices.last() as NoticeFacts).applied)
    }

    @Test
    fun grayLeftOnWhenTheGrantGoesIsToldAndPutBackOnceItReturns() = runBlocking {
        dnd.access = false
        val grayscale = FakeGrayscale(USER_OFF)
        val controller = controller(grayscale)
        moveTo(at("22:30"))
        controller.update()
        grayscale.writable = false
        controller.endNow()
        assertEquals(GRAYSCALE_ON, grayscale.values)
        assertEquals(StillOn.GRAYSCALE, controller.stillOn.value)
        assertEquals(StillOn.GRAYSCALE, notices.last())
        grayscale.writable = true
        controller.update()
        assertEquals(USER_OFF, grayscale.values)
        assertNull(controller.stillOn.value)
        assertNull(notices.last())
    }

    @Test
    fun grayTheUserTurnedOffByHandIsNotReportedAsLeftOn() = runBlocking {
        val grayscale = FakeGrayscale(USER_OFF)
        val controller = controller(grayscale)
        moveTo(at("22:30"))
        controller.update()
        grayscale.writable = false
        grayscale.values = USER_OFF
        controller.endNow()
        assertNull(controller.stillOn.value)
    }

    @Test
    fun valuesTheUserNeverHadAreRestoredAsNotSet() = runBlocking {
        val notSet = GrayscaleValues(enabled = null, mode = null)
        val grayscale = FakeGrayscale(notSet)
        val controller = controller(grayscale)
        moveTo(at("22:30"))
        controller.update()
        controller.restore()
        assertEquals(notSet, grayscale.values)
    }

    @Test
    fun theFirstPassRunsAsSoonAsTheLoopStarts() = runTest {
        val controller = controller(FakeGrayscale(USER_OFF))
        moveTo(at("22:30"))
        val loop = launch { controller.runWhile { true } }
        runCurrent()
        assertEquals(listOf(DisplayState.WIND_DOWN), dnd.applied)
        loop.cancel()
    }
}
