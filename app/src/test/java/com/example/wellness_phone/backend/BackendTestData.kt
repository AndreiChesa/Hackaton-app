package com.example.wellness_phone.backend

import java.io.File

// Unit tests run with the module directory as working directory.
fun sampleBody(endpoint: String): String = File("src/main/assets/backend$endpoint.json").readText()

val SAMPLE_GRID: List<List<Int>> = List(7) { day -> List(24) { hour -> if (hour == 21) 10 + day else 0 } }

fun sampleWeeklyReviewRequest(budgetMinutes: Int? = 110, lastPlan: String? = "If it is Thursday at 21:00, then I read.") =
    WeeklyReviewRequest(
        checkIn = CheckIn(feltControl = 3, focus = 4, nightsSleepDelayed = 2, weekMood = 4, offlineSatisfaction = 3),
        tasksDone = 9,
        taggedMinutesByHour = SAMPLE_GRID,
        baselineMinutesPerDay = 120,
        daysCounted = 7,
        budgetMinutes = budgetMinutes,
        lastPlan = lastPlan,
        taskTitles = listOf("Read 10 pages"),
    )
