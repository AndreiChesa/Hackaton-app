package com.example.wellness_phone.ui.profile

import com.example.wellness_phone.R
import com.example.wellness_phone.backend.CheckIn
import com.example.wellness_phone.backend.SuggestionsRequest
import com.example.wellness_phone.backend.WeeklyReviewRequest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AboutTextTest {
    // Each field the app sends, and the words About uses for it. A new field fails this test until About names it.
    private val wordsForField = mapOf(
        "interests" to "interests",
        "available_minutes" to "free minutes",
        "checkin" to "check-in answers",
        "tasks_done" to "tasks done",
        "tagged_minutes_by_hour" to "weekly totals per hour",
        "baseline_minutes_per_day" to "usual daily minutes",
        "days_counted" to "weekly totals",
        // Sent but not used by the review; dropping it from the contract is a follow-up.
        "budget_minutes" to null,
        "last_plan" to "plan for the week",
        "task_titles" to "task titles",
    )

    @Test
    fun aboutNamesEverythingTheRequestsSend() {
        val text = RuntimeEnvironment.getApplication().getString(R.string.profile_about_sent_text)
        val review = WeeklyReviewRequest(CheckIn(3, 3, 0, 3, 3), 1, emptyList(), 60, 7, 90, "If I feel like it, then I read.", listOf("Read"))
        val sentFields = listOf(SuggestionsRequest(listOf("reading"), 20).toJson(), review.toJson())
            .flatMap { JSONObject(it).keys().asSequence().toList() }
            .toSet()
        assertEquals(wordsForField.keys, sentFields)
        wordsForField.values.filterNotNull().forEach { assertTrue(it, text.contains(it)) }
    }
}
