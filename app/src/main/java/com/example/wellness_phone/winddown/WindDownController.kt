package com.example.wellness_phone.winddown

import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.usageDayStart
import com.example.wellness_phone.detection.windDownSince
import com.example.wellness_phone.monitor.logLoopFailure
import com.example.wellness_phone.monitor.runLoopStep
import com.example.wellness_phone.nudge.NudgeSettingsSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import java.time.LocalTime

private const val CHECK_INTERVAL_MS = 60_000L
private const val TAG = "WindDown"

/** Color correction values: enabled flag and mode. */
data class GrayscaleValues(val enabled: Int, val mode: Int)

// Daltonizer mode 0 is monochromacy, i.e. grayscale.
val GRAYSCALE_ON = GrayscaleValues(enabled = 1, mode = 0)

interface GrayscaleSetting {
    fun canWrite(): Boolean
    fun read(): GrayscaleValues
    fun write(values: GrayscaleValues)
}

interface DndRules {
    fun hasAccess(): Boolean

    /** Switches the app's rules to [state] and says what they now do to the phone; nothing without access. */
    fun activate(state: DisplayState): AppliedEffects
}

fun interface WindDownNotice {
    fun show(facts: NoticeFacts?)
}

/** Survives a process restart, so grayscale is restored even if the app was killed while it was on. */
interface WindDownMemory {
    var marks: EndMarks
    var savedGrayscale: GrayscaleValues?
}

/**
 * Applies the wanted display state and puts back what was there before. The Do Not Disturb part is an
 * app-owned rule, so turning it off never touches a Do Not Disturb the user switched on themselves.
 */
class WindDownController(
    private val clock: Clock,
    private val nudgeSettings: NudgeSettingsSource,
    private val settings: WindDownSettingsSource,
    private val riskyWindows: suspend () -> List<RiskyWindow>,
    private val memory: WindDownMemory,
    private val grayscale: GrayscaleSetting,
    private val dnd: DndRules,
    private val notice: WindDownNotice,
) {
    private val current = MutableStateFlow(DisplayState.NONE)
    private var lastApplied: Decision? = null

    val state: StateFlow<DisplayState> = current.asStateFlow()

    suspend fun runWhile(active: () -> Boolean) {
        val onFailure = logLoopFailure(TAG)
        while (active()) {
            runLoopStep(onFailure) { update() }
            delay(CHECK_INTERVAL_MS)
        }
    }

    suspend fun update() {
        val windDown = nudgeSettings.current().windDown
        apply(decideNow(), windDown)
    }

    /** "Turn off for tonight" / "Turn off now", and the debug Stop button. */
    suspend fun endNow() {
        val decision = decideNow()
        val marks = memory.marks
        memory.marks = when (decision.state) {
            DisplayState.NONE -> marks
            DisplayState.WIND_DOWN -> endWindDown(marks)
            DisplayState.RISKY_HOUR -> marks.copy(windowEndedAt = decision.windowStart)
        }
        update()
    }

    /** Debug and demo (#20): wind-down now, whatever the time. */
    suspend fun startNow() {
        memory.marks = memory.marks.copy(forcedOn = true)
        update()
    }

    /** Called when the monitor stops: everything back to how the user had it. */
    fun restore() {
        apply(NO_DISPLAY_CHANGE, windDown = null)
    }

    @Synchronized
    private fun apply(decision: Decision, windDown: LocalTime?) {
        val grayWritten = applyGrayscale(wanted = decision.state != DisplayState.NONE)
        if (decision != lastApplied) {
            val ruleEffects = dnd.activate(decision.state)
            val applied = ruleEffects.copy(gray = ruleEffects.gray || grayWritten)
            notice.show(windDown?.let { noticeFacts(decision, it, applied) })
            lastApplied = decision
        }
        current.value = decision.state
    }

    // Saves the user's values only on the way in and writes them back only on the way out, so repeated calls
    // change nothing and a grayscale the user had on stays on. True when the screen is gray through this setting.
    private fun applyGrayscale(wanted: Boolean): Boolean {
        if (!grayscale.canWrite()) return false
        val saved = memory.savedGrayscale
        if (wanted && saved == null) {
            memory.savedGrayscale = grayscale.read()
            grayscale.write(GRAYSCALE_ON)
        } else if (!wanted && saved != null) {
            grayscale.write(saved)
            memory.savedGrayscale = null
        }
        return wanted
    }

    private suspend fun endWindDown(marks: EndMarks): EndMarks {
        val now = clock.instant()
        val inWindDownHours = windDownSince(now, nudgeSettings.current().windDown, clock.zone) != null
        // A demo start outside the evening only clears itself, so the real wind-down tonight still runs.
        if (marks.forcedOn && !inWindDownHours) return marks.copy(forcedOn = false)
        return marks.copy(forcedOn = false, nightEndedFor = usageDayStart(now, clock.zone))
    }

    private suspend fun decideNow(): Decision = decideDisplayState(
        now = clock.instant(),
        zone = clock.zone,
        windDown = nudgeSettings.current().windDown,
        riskyWindows = riskyWindows(),
        settings = settings.current(),
        marks = memory.marks,
    )
}
