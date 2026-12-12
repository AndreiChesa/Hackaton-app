package com.example.wellness_phone.demo

import com.example.wellness_phone.data.HourlyUsageEntity
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

const val DEMO_HISTORY_DAYS = 28L
private const val DEMO_SEED = 20

// Synthetic, not anyone's real usage: minutes on tagged apps per hour, before a ±20% jitter.
// Weekday evenings 21:00-23:00 are heavy, lunch is a smaller bump, weekends stay under the risky threshold.
private val WEEKDAY_MINUTES = mapOf(8 to 6, 13 to 20, 18 to 8, 21 to 42, 22 to 48, 23 to 10)
private val WEEKEND_MINUTES = mapOf(11 to 10, 16 to 12, 21 to 12)

// The first tagged app takes the biggest share of each hour, the next ones less.
private val PACKAGE_WEIGHTS = listOf(5, 3, 2, 1, 1)

private const val JITTER_MIN = 0.8
private const val JITTER_RANGE = 0.4

/** The [DEMO_HISTORY_DAYS] days before [today], always the same rows for the same [today] and [packages]. */
fun demoHourlyUsage(today: LocalDate, packages: List<String>): List<HourlyUsageEntity> {
    val random = Random(DEMO_SEED)
    val sortedPackages = packages.sorted()
    return (DEMO_HISTORY_DAYS downTo 1).flatMap { daysBack ->
        val date = today.minusDays(daysBack)
        minutesProfile(date).flatMap { (hour, baseMinutes) ->
            val total = baseMinutes * (JITTER_MIN + JITTER_RANGE * random.nextDouble())
            splitAcrossApps(date, hour, total, sortedPackages)
        }
    }
}

private fun minutesProfile(date: LocalDate): Map<Int, Int> =
    if (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) WEEKEND_MINUTES else WEEKDAY_MINUTES

// Whole minutes, so subtracting them again on clear is exact.
private fun splitAcrossApps(date: LocalDate, hour: Int, total: Double, packages: List<String>): List<HourlyUsageEntity> {
    val weights = packages.indices.map { PACKAGE_WEIGHTS[it % PACKAGE_WEIGHTS.size] }
    val weightSum = weights.sum()
    return packages.mapIndexedNotNull { index, packageName ->
        val minutes = (total * weights[index] / weightSum).roundToInt()
        if (minutes == 0) null else HourlyUsageEntity(date.toString(), hour, packageName, minutes.toDouble())
    }
}
