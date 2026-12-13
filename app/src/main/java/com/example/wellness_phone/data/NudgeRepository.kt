package com.example.wellness_phone.data

import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.detection.RiskFlag
import java.time.Instant

// CLOSED_APP is "Close app" and the back button. LEFT is leaving the pause screen without a choice (Home, app switcher).
enum class NudgeChoice { CLOSED_APP, TASK, BREAK, OPEN_ANYWAY, LEFT }

class NudgeRepository(private val dao: NudgeDao) {

    // Returns the row id, so the nudge screen can store the user's choice on it.
    suspend fun record(flag: RiskFlag): Long =
        dao.insert(NudgeLogEntity(packageName = flag.packageName, reason = flag.reason.name, atMillis = flag.at.toEpochMilli()))

    suspend fun flagsSince(from: Instant): List<RiskFlag> =
        dao.nudgesSince(from.toEpochMilli()).map { it.toRiskFlag() }

    suspend fun setChoice(id: Long, choice: NudgeChoice) = dao.setChoice(id, choice.name)

    /** When the last pause since [from] that the user answered with "Open anyway" appeared, or null. */
    suspend fun lastOpenedAnywaySince(from: Instant): Instant? =
        dao.nudgesSince(from.toEpochMilli())
            .lastOrNull { it.choice == NudgeChoice.OPEN_ANYWAY.name }
            ?.let { Instant.ofEpochMilli(it.atMillis) }
}

private fun NudgeLogEntity.toRiskFlag() =
    RiskFlag(packageName, Instant.ofEpochMilli(atMillis), FlagReason.valueOf(reason))
