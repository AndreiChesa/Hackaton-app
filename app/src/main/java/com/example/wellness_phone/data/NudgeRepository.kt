package com.example.wellness_phone.data

import com.example.wellness_phone.detection.FlagReason
import com.example.wellness_phone.detection.RiskFlag
import java.time.Instant

enum class NudgeChoice { TASK, BREAK, OPEN_ANYWAY, DISMISSED }

class NudgeRepository(private val dao: NudgeDao) {

    // Returns the row id, so the nudge screen can store the user's choice on it.
    suspend fun record(flag: RiskFlag): Long =
        dao.insert(NudgeLogEntity(packageName = flag.packageName, reason = flag.reason.name, atMillis = flag.at.toEpochMilli()))

    suspend fun flagsSince(from: Instant): List<RiskFlag> =
        dao.nudgesSince(from.toEpochMilli()).map { it.toRiskFlag() }

    suspend fun setChoice(id: Long, choice: NudgeChoice) = dao.setChoice(id, choice.name)
}

private fun NudgeLogEntity.toRiskFlag() =
    RiskFlag(packageName, Instant.ofEpochMilli(atMillis), FlagReason.valueOf(reason))
