package com.example.wellness_phone.monitor

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler

/**
 * Runs one step of a long-running loop. A failed step (a database hiccup, a system service throwing) is reported
 * and the loop carries on with the next step; cancellation still stops the loop.
 */
suspend fun runLoopStep(onFailure: (Exception) -> Unit, step: suspend () -> Unit) {
    try {
        step()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        onFailure(failure)
    }
}

fun logLoopFailure(tag: String): (Exception) -> Unit = { Log.w(tag, "Loop step failed; trying again next time", it) }

// Last line of defence for a scope: an uncaught exception is logged instead of crashing the app.
fun loggingExceptionHandler(tag: String) = CoroutineExceptionHandler { _, failure ->
    Log.e(tag, "Uncaught exception in a background job", failure)
}
