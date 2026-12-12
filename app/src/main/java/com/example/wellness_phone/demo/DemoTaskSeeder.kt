package com.example.wellness_phone.demo

import android.content.SharedPreferences
import androidx.room.withTransaction
import com.example.wellness_phone.data.AppDatabase
import com.example.wellness_phone.data.CompletionVerification
import com.example.wellness_phone.data.InterestEntity
import com.example.wellness_phone.data.TaskCompletionEntity
import com.example.wellness_phone.data.TaskEntity
import com.example.wellness_phone.data.TaskSource
import com.example.wellness_phone.data.WeeklyCheckInEntity
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

private const val KEY_TASKS = "seeded_task_ids"
private const val KEY_COMPLETIONS = "seeded_completion_ids"
private const val KEY_INTERESTS = "seeded_interest_ids"
private const val KEY_CHECK_IN_WEEK = "seeded_check_in_week"

private const val TASK_SEED = 21

// Active days of the four weeks before the current one, oldest first: a full week, a short week, its
// 6-day repair, a full week. With the current week's 3 so far the demo tells the streak story (#16).
val DEMO_PAST_WEEK_ACTIVE_DAYS = listOf(5, 3, 6, 6)
const val DEMO_CURRENT_WEEK_ACTIVE_DAYS = 3

// Synthetic tasks, not anyone's real ones. Stored as suggested, so the pause screen offers the presenter's own first.
private val DEMO_TASKS = listOf("Read 10 pages" to 15, "Go for a walk" to 20, "Stretch" to 10, "Call a friend" to 15, "Tidy the desk" to 10)
private val DEMO_INTERESTS = listOf("reading", "walking", "guitar")
private const val DEMO_IF_THEN_PLAN = "If it's Thursday at 21:00, then I read 10 pages."

// Completions land at 08:00-21:59, well clear of the 04:00 day boundary.
private const val FIRST_HOUR = 8
private const val HOUR_COUNT = 14

/** The demo interests the user does not have yet, compared without case, so "Reading" is not added next to "reading". */
fun demoInterestsToAdd(existing: List<String>): List<String> =
    DEMO_INTERESTS.filter { demo -> existing.none { it.trim().equals(demo, ignoreCase = true) } }

/**
 * Tasks, completions, interests and last week's check-in for the demo (#20). The ids of the inserted rows are
 * remembered in the preferences, so clearing removes exactly those and nothing the user created.
 */
class DemoTaskSeeder(
    private val database: AppDatabase,
    private val prefs: SharedPreferences,
    private val clock: Clock,
) {
    private val taskDao = database.taskDao()
    private val settingsDao = database.settingsDao()
    private val streakDao = database.streakDao()

    suspend fun seed() {
        val today = LocalDate.now(clock)
        val currentMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val random = Random(TASK_SEED)
        val firstMonday = currentMonday.minusWeeks(DEMO_PAST_WEEK_ACTIVE_DAYS.size.toLong())

        database.withTransaction {
            val taskIds = DEMO_TASKS.map { (title, minutes) ->
                taskDao.insertTask(
                    TaskEntity(
                        title = title,
                        durationMinutes = minutes,
                        place = null,
                        source = TaskSource.SUGGESTED,
                        createdAtMillis = millisAt(firstMonday, FIRST_HOUR),
                    ),
                )
            }
            val completionIds = activeDays(currentMonday, today, random).flatMap { date ->
                List(1 + random.nextInt(2)) {
                    taskDao.insertCompletion(
                        TaskCompletionEntity(
                            taskId = taskIds[random.nextInt(taskIds.size)],
                            completedAtMillis = millisAt(date, FIRST_HOUR + random.nextInt(HOUR_COUNT), random.nextInt(60)),
                            verification = CompletionVerification.MANUAL,
                        ),
                    )
                }
            }
            val existing = settingsDao.observeInterests().first().map { it.name }
            val interestIds = demoInterestsToAdd(existing).map { settingsDao.insertInterest(InterestEntity(name = it)) }
                .filter { it != -1L }

            // A check-in the user already gave for last week stays theirs.
            val lastMonday = currentMonday.minusWeeks(1)
            val seedCheckIn = streakDao.checkIn(lastMonday.toString()) == null
            if (seedCheckIn) streakDao.upsertCheckIn(demoCheckIn(lastMonday))

            val editor = prefs.edit()
                .putStringSet(KEY_TASKS, taskIds.toIdSet())
                .putStringSet(KEY_COMPLETIONS, completionIds.toIdSet())
                .putStringSet(KEY_INTERESTS, interestIds.toIdSet())
            if (seedCheckIn) editor.putString(KEY_CHECK_IN_WEEK, lastMonday.toString())
            editor.apply()
        }
    }

    suspend fun clear() {
        val taskIds = prefs.ids(KEY_TASKS)
        val completionIds = prefs.ids(KEY_COMPLETIONS)
        val interestIds = prefs.ids(KEY_INTERESTS)
        val checkInWeek = prefs.getString(KEY_CHECK_IN_WEEK, null)
        database.withTransaction {
            taskDao.deleteCompletions(completionIds)
            taskDao.archiveTasks(taskIds)
            taskDao.deleteTasksWithoutCompletions(taskIds)
            settingsDao.deleteInterests(interestIds)
            checkInWeek?.let { streakDao.deleteCheckIn(it) }
        }
        prefs.edit().remove(KEY_TASKS).remove(KEY_COMPLETIONS).remove(KEY_INTERESTS).remove(KEY_CHECK_IN_WEEK).apply()
    }

    // Days are picked with the seeded random, so the same clock day always gives the same story. Early in the
    // week there are fewer than 3 days before today, so the current week gets what is there.
    private fun activeDays(currentMonday: LocalDate, today: LocalDate, random: Random): List<LocalDate> {
        val pastWeeks = DEMO_PAST_WEEK_ACTIVE_DAYS.flatMapIndexed { index, count ->
            val monday = currentMonday.minusWeeks((DEMO_PAST_WEEK_ACTIVE_DAYS.size - index).toLong())
            pickDays(monday, 7, count, random)
        }
        val elapsed = Duration.between(currentMonday.atStartOfDay(), today.atStartOfDay()).toDays().toInt()
        return pastWeeks + pickDays(currentMonday, elapsed, minOf(DEMO_CURRENT_WEEK_ACTIVE_DAYS, elapsed), random)
    }

    private fun pickDays(monday: LocalDate, among: Int, count: Int, random: Random): List<LocalDate> =
        (0 until among).shuffled(random).take(count).sorted().map { monday.plusDays(it.toLong()) }

    private fun demoCheckIn(weekStart: LocalDate) = WeeklyCheckInEntity(
        weekStart = weekStart.toString(),
        feltControl = 3,
        focus = 3,
        nightsSleepDelayed = 2,
        weekMood = 4,
        offlineSatisfaction = 4,
        ifThenPlan = DEMO_IF_THEN_PLAN,
        answeredAtMillis = millisAt(weekStart.plusDays(6), 20),
    )

    private fun millisAt(date: LocalDate, hour: Int, minute: Int = 0): Long =
        date.atTime(hour, minute).atZone(clock.zone).toInstant().toEpochMilli()

    private fun List<Long>.toIdSet(): Set<String> = map { it.toString() }.toSet()

    private fun SharedPreferences.ids(key: String): List<Long> = getStringSet(key, emptySet()).orEmpty().map { it.toLong() }
}
