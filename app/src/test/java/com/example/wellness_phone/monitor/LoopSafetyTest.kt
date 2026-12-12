package com.example.wellness_phone.monitor

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoopSafetyTest {
    private val failures = mutableListOf<Exception>()

    @Test
    fun failedStepIsReportedAndTheLoopGoesOn() = runBlocking {
        var steps = 0
        repeat(3) { round ->
            runLoopStep(failures::add) {
                steps++
                if (round == 1) error("database hiccup")
            }
        }

        assertEquals(3, steps)
        assertEquals("database hiccup", failures.single().message)
    }

    @Test
    fun cancellationIsNotSwallowed() = runBlocking {
        val thrown = runCatching { runLoopStep(failures::add) { throw CancellationException("stopped") } }

        assertTrue(thrown.exceptionOrNull() is CancellationException)
        assertTrue(failures.isEmpty())
    }
}
