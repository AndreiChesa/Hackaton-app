package com.example.wellness_phone.spike

import android.content.Context
import android.os.Process
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SpikeLog {
    const val TAG = "A0Spike"
    private const val FILE_NAME = "a0spike.log"
    private const val HEARTBEAT_EVENT = "HB"
    private const val STALE_AFTER_SECONDS = 65L
    private val pidPattern = Regex("pid=(\\d+)")
    private val atPattern = Regex("at=(\\d+)")

    fun record(context: Context, event: String, details: String = "") {
        val line = "${clockTime(System.currentTimeMillis())} $event $details".trim()
        Log.i(TAG, line)
        logFile(context).appendText(line + "\n")
    }

    fun clear(context: Context) {
        logFile(context).delete()
    }

    fun clockTime(millis: Long): String =
        SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(Date(millis))

    fun summary(context: Context): String {
        val lines = logFile(context).takeIf { it.exists() }?.readLines().orEmpty()
        val heartbeats = lines.filter { " $HEARTBEAT_EVENT " in it }
        if (heartbeats.isEmpty()) return "No heartbeats logged yet.\nService running now: ${SpikeService.runningPid != 0}"
        val pids = heartbeats.mapNotNull { pidPattern.find(it)?.groupValues?.get(1) }.distinct()
        val times = heartbeats.mapNotNull { atPattern.find(it)?.groupValues?.get(1)?.toLongOrNull() }
        val now = System.currentTimeMillis()
        val ageSeconds = times.lastOrNull()?.let { (now - it) / 1000 }
        val maxGapSeconds = times.zipWithNext { a, b -> (b - a) / 1000 }.maxOrNull() ?: 0
        val runningPid = SpikeService.runningPid
        val lastPid = pids.last().toInt()
        val destroyed = lines.any { " DESTROY" in it }
        val verdict = when {
            runningPid == 0 -> "FAIL: service is not running now (no DESTROY line means the OS killed it)"
            runningPid != lastPid -> "FAIL: pid changed ($lastPid in last heartbeat, $runningPid now)"
            destroyed -> "FAIL: DESTROY logged"
            ageSeconds == null || ageSeconds > STALE_AFTER_SECONDS ->
                "SUSPECT: last heartbeat is ${ageSeconds}s old. Fine if the screen was just off, tap Refresh with the screen on and check again"
            else -> "OK: running, same pid, last heartbeat ${ageSeconds}s old"
        }
        return listOf(
            "VERDICT: $verdict",
            "Service running now: ${runningPid != 0} (pid now ${Process.myPid()}, service pid ${if (runningPid == 0) "-" else runningPid})",
            "Last heartbeat age: ${ageSeconds}s, largest gap: ${maxGapSeconds}s (gaps while asleep are expected)",
            "Heartbeats: ${heartbeats.size}, distinct pids in log: ${pids.size}",
            "First: ${heartbeats.first()}",
            "Last: ${heartbeats.last()}",
            "Last log line: ${lines.last()}",
        ).joinToString("\n")
    }

    private fun logFile(context: Context) = File(context.filesDir, FILE_NAME)
}
