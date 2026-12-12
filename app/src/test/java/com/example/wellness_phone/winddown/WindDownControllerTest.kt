package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.nudge.DefaultNudgeSettings
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant

internal val USER_COLOR_CORRECTION = GrayscaleValues(enabled = 1, mode = 12)
internal val USER_OFF = GrayscaleValues(enabled = 0, mode = 12)

internal class FakeGrayscale(var values: GrayscaleValues, var writable: Boolean = true) : GrayscaleSetting {
    var writes = 0
    override fun canWrite() = writable
    override fun read() = values
    override fun write(values: GrayscaleValues) {
        writes++
        this.values = values
    }
}

internal class FakeDnd(var access: Boolean = true) : DndRules {
    val applied = mutableListOf<DisplayState>()
    override fun hasAccess() = access
    override fun activate(state: DisplayState): AppliedEffects {
        applied += state
        if (!access || state == DisplayState.NONE) return AppliedEffects.NOTHING
        return AppliedEffects(gray = true, quiet = state == DisplayState.WIND_DOWN)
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
    private val notices = mutableListOf<NoticeFacts?>()
    private val evening = RiskyWindow(DayOfWeek.MONDAY, 19, 21, 30.0)

    private fun controller(
        grayscale: GrayscaleSetting,
        settings: WindDownSettings = WindDownSettings(windDownEnabled = true, riskyGrayscaleEnabled = true),
    ) = WindDownController(
        clock, DefaultNudgeSettings, { settings }, { listOf(evening) }, memory, grayscale, dnd,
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
    fun demoStartAndStopInDaytimeLeavesTonightsWindDown() = runBlocking {
        val controller = controller(FakeGrayscale(USER_OFF))
        controller.startNow()
        assertEquals(DisplayState.WIND_DOWN, controller.state.value)
        controller.endNow()
        assertEquals(DisplayState.NONE, controller.state.value)
        moveTo(at("22:30"))
        controller.update()
        assertEquals(DisplayState.WIND_DOWN, controller.state.value)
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
        assertEquals(AppliedEffects(gray = true, quiet = false), notices.single()?.applied)
    }

    @Test
    fun dndWithoutGrayscaleIsToldAsGrayAndQuiet() = runBlocking {
        moveTo(at("22:30"))
        controller(FakeGrayscale(USER_OFF, writable = false)).update()
        assertEquals(AppliedEffects(gray = true, quiet = true), notices.single()?.applied)
    }
}
