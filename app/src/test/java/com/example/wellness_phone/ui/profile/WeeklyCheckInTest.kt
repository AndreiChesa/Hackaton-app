package com.example.wellness_phone.ui.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyCheckInTest {

    private val allAnswered = mapOf(
        CheckInQuestion.FELT_CONTROL to 4,
        CheckInQuestion.FOCUS to 3,
        CheckInQuestion.NIGHTS_SLEEP_DELAYED to 2,
        CheckInQuestion.WEEK_MOOD to 4,
        CheckInQuestion.OFFLINE_SATISFACTION to 5,
    )

    @Test
    fun scalesMatchTheBackendContract() {
        assertEquals(1..5, CheckInQuestion.FELT_CONTROL.scale)
        assertEquals(1..5, CheckInQuestion.FOCUS.scale)
        assertEquals(0..7, CheckInQuestion.NIGHTS_SLEEP_DELAYED.scale)
        assertEquals(1..5, CheckInQuestion.WEEK_MOOD.scale)
        assertEquals(1..5, CheckInQuestion.OFFLINE_SATISFACTION.scale)
    }

    @Test
    fun fiveAnswersInRangeAreComplete() {
        assertTrue(isComplete(allAnswered))
    }

    @Test
    fun noAnswersAreNotComplete() {
        assertFalse(isComplete(emptyMap()))
    }

    @Test
    fun aMissingAnswerIsNotComplete() {
        assertFalse(isComplete(allAnswered - CheckInQuestion.WEEK_MOOD))
    }

    @Test
    fun zeroEveningsIsAValidAnswer() {
        assertTrue(isComplete(allAnswered + (CheckInQuestion.NIGHTS_SLEEP_DELAYED to 0)))
    }

    @Test
    fun anAnswerOutsideItsScaleIsNotComplete() {
        assertFalse(isComplete(allAnswered + (CheckInQuestion.FELT_CONTROL to 0)))
        assertFalse(isComplete(allAnswered + (CheckInQuestion.NIGHTS_SLEEP_DELAYED to 8)))
    }
}
