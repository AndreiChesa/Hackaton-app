package com.example.wellness_phone.spike

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SpikeLog {
    const val TAG = "A0Spike"
    private const val FILE_NAME = "a0spike.log"
    private const val HEARTBEAT_EVENT = "HB"
    private val pidPattern = Regex("pid=(\\d+)")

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
        if (heartbeats.isEmpty()) return "No heartbeats logged yet."
        val pids = heartbeats.mapNotNull { pidPattern.find(it)?.groupValues?.get(1) }.distinct()
        val lastEvent = lines.last()
        return listOf(
            "Heartbeats: ${heartbeats.size}, pid changes: ${pids.size - 1}",
            "First: ${heartbeats.first()}",
            "Last: ${heartbeats.last()}",
            "Last log line: $lastEvent",
        ).joinToString("\n")
    }

    private fun logFile(context: Context) = File(context.filesDir, FILE_NAME)
}
