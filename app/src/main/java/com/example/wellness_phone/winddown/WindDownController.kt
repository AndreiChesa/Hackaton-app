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
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val CHECK_INTERVAL = Duration.ofMinutes(1)
private const val TAG = "WindDown"

/** Color correction values: enabled flag and mode; null where the phone has no value, which is put back as none. */
data class GrayscaleValues(val enabled: Int?, val mode: Int?)

// Daltonizer mode 0 is monochromacy, i.e. grayscale.
val GRAYSCALE_ON = GrayscaleValues(enabled = 1, mode = 0)

interface GrayscaleSetting {
    fun canWrite(): Boolean
    fun read(): GrayscaleValues

    /** False when the system refused the write. */
    fun write(values: GrayscaleValues): Boolean
}

interface DndRules {
    fun hasAccess(): Boolean

    /**
     * Tries to switch the app's rules to [state] and returns the state they are really in afterwards: the old one
     * when the system refused, for example after Do Not Disturb access was taken away.
     */
    fun activate(state: DisplayState): DisplayState
}

fun interface WindDownNotice {
    fun show(content: NoticeContent?)
}

/** Survives a process restart, so grayscale is restored even if the app was killed while it was on. */
interface WindDownMemory {
    var marks: EndMarks
    var savedGrayscale: GrayscaleValues?
}

private enum class ScreenGray { OFF, ON, LEFT_ON }

// What the rules were last switched for; a change in either is a reason to switch them again.
private data class RulesInput(val decision: Decision, val dndAccess: Boolean)

/** The wait before the next pass: at most the interval, and never past a wind-down start or a full hour. */
fun untilNextPass(now: Instant, windDown: LocalTime, zone: ZoneId): Duration {
    val local = now.atZone(zone)
    val nextHour = local.truncatedTo(ChronoUnit.HOURS).plusHours(1)
    val windDownToday = local.with(windDown)
    val nextWindDown = if (windDownToday.isAfter(local)) windDownToday else windDownToday.plusDays(1)
    return minOf(CHECK_INTERVAL, Duration.between(local, nextHour), Duration.between(local, nextWindDown))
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
    private val leftOn = MutableStateFlow<StillOn?>(null)
    private var lastRulesInput: RulesInput? = null
    private var rulesState = DisplayState.NONE
    private var shownNotice: NoticeContent? = null

    val state: StateFlow<DisplayState> = current.asStateFlow()

    /** Something the app switched on and cannot switch off until a permission comes back. */
    val stillOn: StateFlow<StillOn?> = leftOn.asStateFlow()

    // The first pass runs at once, so a start after a force-stop puts the screen back straight away.
    suspend fun runWhile(active: () -> Boolean) {
        val onFailure = logLoopFailure(TAG)
        while (active()) {
            runLoopStep(onFailure) { update() }
            delay(untilNextPass(clock.instant(), nudgeSettings.current().windDown, clock.zone).toMillis())
        }
    }

    suspend fun update() = pass(force = false)

    /** "Check now" and the app coming back to the front: switches the rules again even if nothing seems to have changed. */
    suspend fun checkNow() = pass(force = true)

    /** "Turn off for tonight" / "Turn off now", and the debug Stop button. */
    suspend fun endNow() {
        val decision = decideNow()
        val marks = memory.marks
        memory.marks = when (decision.state) {
            DisplayState.NONE -> marks
            DisplayState.WIND_DOWN -> endWindDown(marks)
            DisplayState.RISKY_HOUR -> marks.copy(windowEndedAt = decision.windowStart)
        }
        checkNow()
    }

    /** Demo mode (#20) back on real time: forgets "Turn off" taps made on a clock moved ahead. */
    fun forgetEndsAfter(now: Instant) {
        memory.marks = memory.marks.withoutEndsAfter(now)
    }

    /** Debug and demo (#20): wind-down now, whatever the time. */
    suspend fun startNow() {
        memory.marks = memory.marks.copy(forcedOn = true)
        update()
    }

    /** Called when the monitor stops: everything back to how the user had it. */
    fun restore() {
        apply(NO_DISPLAY_CHANGE, windDown = null, force = true)
    }

    private suspend fun pass(force: Boolean) {
        val windDown = nudgeSettings.current().windDown
        apply(decideNow(), windDown, force)
    }

    // The rules are switched again whenever the decision or the access changed, and on every pass while one is
    // left on, so a permission that comes back mends the phone without waiting for the next decision change.
    @Synchronized
    private fun apply(decision: Decision, windDown: LocalTime?, force: Boolean) {
        val gray = applyGrayscale(wanted = decision.state != DisplayState.NONE)
        val input = RulesInput(decision, dnd.hasAccess())
        val switchRules = force || input != lastRulesInput || rulesLeftOn(decision)
        if (switchRules) {
            rulesState = dnd.activate(decision.state)
            lastRulesInput = input
        }
        val stillOn = stillOnAfter(decision, gray)
        val applied = ruleEffects(rulesState).let { it.copy(gray = it.gray || gray == ScreenGray.ON) }
        tell(stillOn ?: windDown?.let { noticeFacts(decision, it, applied) }, always = switchRules)
        leftOn.value = stillOn
        current.value = decision.state
    }

    private fun rulesLeftOn(decision: Decision) = rulesState != DisplayState.NONE && rulesState != decision.state

    private fun stillOnAfter(decision: Decision, gray: ScreenGray): StillOn? = when {
        rulesLeftOn(decision) -> stillOnFor(rulesState)
        gray == ScreenGray.LEFT_ON -> StillOn.GRAYSCALE
        else -> null
    }

    // Posted again after every rule switch, so a notice the user swiped away comes back with the truth.
    private fun tell(content: NoticeContent?, always: Boolean) {
        if (!always && content == shownNotice) return
        notice.show(content)
        shownNotice = content
    }

    // Saves the user's values only on the way in and writes them back only on the way out, so repeated calls
    // change nothing and a grayscale the user had on stays on.
    private fun applyGrayscale(wanted: Boolean): ScreenGray {
        val saved = memory.savedGrayscale
        return when {
            wanted && saved == null -> turnGray()
            wanted -> ScreenGray.ON
            saved == null -> ScreenGray.OFF
            else -> putBack(saved)
        }
    }

    private fun turnGray(): ScreenGray {
        if (!grayscale.canWrite()) return ScreenGray.OFF
        memory.savedGrayscale = grayscale.read()
        if (grayscale.write(GRAYSCALE_ON)) return ScreenGray.ON
        memory.savedGrayscale = null
        return ScreenGray.OFF
    }

    // The saved values stay until they are written, so the user's own come back once the grant is there again.
    private fun putBack(saved: GrayscaleValues): ScreenGray {
        if (grayscale.canWrite() && grayscale.write(saved)) {
            memory.savedGrayscale = null
            return ScreenGray.OFF
        }
        return if (grayscale.read() == GRAYSCALE_ON) ScreenGray.LEFT_ON else ScreenGray.OFF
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
