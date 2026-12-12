package com.example.wellness_phone.headsup

import com.example.wellness_phone.data.NotificationBudget
import com.example.wellness_phone.data.NotificationKind
import com.example.wellness_phone.data.NotificationLogDao
import com.example.wellness_phone.data.NotificationLogEntity
import com.example.wellness_phone.detection.ZONE
import com.example.wellness_phone.detection.at
import com.example.wellness_phone.time.MovableClock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration

private class FakeLogDao : NotificationLogDao {
    val rows = mutableListOf<NotificationLogEntity>()
    override suspend fun insert(entry: NotificationLogEntity) { rows += entry }
    override suspend fun countShownSince(fromMillis: Long, silencedKind: String) =
        rows.count { it.kind != silencedKind && it.atMillis >= fromMillis }
    override suspend fun countOfKindSince(kind: String, fromMillis: Long) =
        rows.count { it.kind == kind && it.atMillis >= fromMillis }
    override suspend fun windowStartsOfKind(kind: String, fromMillis: Long) =
        rows.filter { it.kind == kind && it.atMillis >= fromMillis }.mapNotNull { it.windowStartMillis }
    override suspend fun deleteAfter(afterMillis: Long) { rows.removeAll { it.atMillis > afterMillis } }
}

class NotificationBudgetTest {
    private val movable = MovableClock(Clock.fixed(at("12:00"), ZONE))
    private val dao = FakeLogDao()
    private val budget = NotificationBudget(dao, movable)

    @Test
    fun allowsThreePerUsageDayThenBlocks() = runBlocking {
        repeat(3) {
            assertTrue(budget.canShow())
            budget.recordShown(NotificationKind.HEADS_UP, it.toLong())
        }
        assertFalse(budget.canShow())
    }

    @Test
    fun budgetResetsAtUsageDayStart() = runBlocking {
        repeat(3) { budget.recordShown(NotificationKind.HEADS_UP, it.toLong()) }
        movable.offset = Duration.ofHours(16) // 04:00 next day
        assertTrue(budget.canShow())
    }

    @Test
    fun nuAcumDoesNotUseTheBudgetButMarksWindowHandled() = runBlocking {
        budget.recordSilenced(at("21:00").toEpochMilli())
        assertEquals(0, budget.shownToday())
        assertTrue(at("21:00").toEpochMilli() in budget.handledWindowStarts())
    }

    @Test
    fun nuAcumSilencesWindowInPlanner() = runBlocking {
        val window = com.example.wellness_phone.detection.RiskyWindow(java.time.DayOfWeek.MONDAY, 21, 22, 30.0)
        budget.recordSilenced(at("21:00", day = 14).toEpochMilli())
        movable.setTo(at("20:55"))
        assertNull(dueHeadsUp(listOf(window), movable.instant(), ZONE, budget.handledWindowStarts()))
    }
}
