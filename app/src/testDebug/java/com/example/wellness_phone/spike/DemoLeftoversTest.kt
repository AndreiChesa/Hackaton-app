package com.example.wellness_phone.spike

import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.NotificationLogEntity
import com.example.wellness_phone.data.NudgeLogEntity
import com.example.wellness_phone.data.TEST_NOW
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TaskEntity
import com.example.wellness_phone.data.WeeklyCheckInEntity
import com.example.wellness_phone.data.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class DemoLeftoversTest {

    private val past = TEST_NOW.minus(Duration.ofDays(3)).toEpochMilli()
    private val future = TEST_NOW.plus(Duration.ofDays(5)).toEpochMilli()

    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        database = inMemoryDatabase()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun rowsDatedAfterRealNowAreRemovedAndEarlierOnesStay() = runBlocking {
        database.streakDao().upsertCheckIn(checkIn("2026-12-07", "If it's Monday, then I walk.", past))
        database.streakDao().upsertCheckIn(checkIn("2026-12-14", "If it's Friday, then I read.", future))
        val taskId = database.taskDao().insertTask(TaskEntity(title = "Stretch", durationMinutes = 10, place = null, createdAtMillis = past))
        database.taskDao().insertCompletion(TaskCompletionEntity(taskId = taskId, completedAtMillis = past, verification = CompletionVerification.MANUAL))
        database.taskDao().insertCompletion(TaskCompletionEntity(taskId = taskId, completedAtMillis = future, verification = CompletionVerification.MANUAL))
        database.nudgeDao().insert(NudgeLogEntity(packageName = "app", reason = "OPENED", atMillis = past))
        database.nudgeDao().insert(NudgeLogEntity(packageName = "app", reason = "OPENED", atMillis = future))
        database.notificationLogDao().insert(NotificationLogEntity(kind = "HEADS_UP", atMillis = future))

        removeRowsDatedAfter(database, TEST_NOW)

        assertEquals("If it's Monday, then I walk.", database.streakDao().latestIfThenPlan())
        assertEquals(listOf(past), database.taskDao().observeCompletionsSince(0).first().map { it.completedAtMillis })
        assertEquals(listOf(past), database.nudgeDao().nudgesSince(0).map { it.atMillis })
        assertEquals(0, database.notificationLogDao().countOfKindSince("HEADS_UP", 0))
    }

    private fun checkIn(weekStart: String, plan: String, answeredAt: Long) = WeeklyCheckInEntity(
        weekStart = weekStart,
        feltControl = 3,
        focus = 3,
        nightsSleepDelayed = 2,
        weekMood = 4,
        offlineSatisfaction = 4,
        ifThenPlan = plan,
        answeredAtMillis = answeredAt,
    )
}
