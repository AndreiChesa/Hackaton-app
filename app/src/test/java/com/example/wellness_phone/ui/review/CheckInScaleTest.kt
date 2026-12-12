package com.example.wellness_phone.ui.review

import com.example.wellness_phone.data.CHECK_IN_SCALE
import com.example.wellness_phone.data.NIGHTS_SLEEP_DELAYED_RANGE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckInScaleTest {

    @Test
    fun aFivePointScaleStaysOnOneRow() {
        assertEquals(listOf(CHECK_IN_SCALE.toList()), scaleRows(CHECK_IN_SCALE))
    }

    @Test
    fun theZeroToSevenScaleWrapsIntoTwoRowsOfFour() {
        assertEquals(listOf(listOf(0, 1, 2, 3), listOf(4, 5, 6, 7)), scaleRows(NIGHTS_SLEEP_DELAYED_RANGE))
    }

    @Test
    fun onlyTheEndsCarryTheirLabel() {
        assertEquals(ScaleEnd.LOW, scaleEnd(1, 1..5))
        assertEquals(ScaleEnd.HIGH, scaleEnd(5, 1..5))
        assertNull(scaleEnd(3, 1..5))
        assertEquals(ScaleEnd.LOW, scaleEnd(0, 0..7))
    }

    @Test
    fun leavingAsksOnlyWhileAnswersAreUnsaved() {
        assertFalse(shouldConfirmDiscard(WeeklyReviewState(step = ReviewStep.CHECK_IN)))
        assertTrue(shouldConfirmDiscard(WeeklyReviewState(step = ReviewStep.CHECK_IN, answers = mapOf(CheckInQuestion.FOCUS to 3))))
        assertFalse(shouldConfirmDiscard(WeeklyReviewState(step = ReviewStep.REVIEW, answers = mapOf(CheckInQuestion.FOCUS to 3))))
    }
}
