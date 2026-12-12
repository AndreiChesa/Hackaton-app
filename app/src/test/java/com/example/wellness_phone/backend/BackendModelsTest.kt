package com.example.wellness_phone.backend

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric because org.json is only a stub in plain JVM unit tests.
@RunWith(RobolectricTestRunner::class)
class BackendModelsTest {

    @Test
    fun suggestionsSampleRoundTrips() {
        val parsed = SuggestionsResponse.parse(sampleBody(SUGGESTIONS_ENDPOINT))!!

        assertEquals(3, parsed.suggestions.size)
        assertEquals(parsed, SuggestionsResponse.parse(parsed.toJson()))
    }

    @Test
    fun weeklyReviewSampleRoundTrips() {
        val parsed = WeeklyReviewResponse.parse(sampleBody(WEEKLY_REVIEW_ENDPOINT))!!

        assertTrue(parsed.plans.size in 1..3)
        assertEquals(parsed, WeeklyReviewResponse.parse(parsed.toJson()))
    }

    @Test
    fun suggestionsRequestHasExactlyTheContractFields() {
        val json = JSONObject(SuggestionsRequest(listOf("gym", "reading"), 20).toJson())

        assertEquals(setOf("interests", "available_minutes"), json.keys().asSequence().toSet())
        assertEquals(20, json.getInt("available_minutes"))
    }

    @Test
    fun weeklyReviewRequestHasExactlyTheContractFields() {
        val json = JSONObject(sampleWeeklyReviewRequest().toJson())

        assertEquals(
            setOf(
                "checkin", "tasks_done", "tagged_minutes_by_hour", "baseline_minutes_per_day", "days_counted",
                "budget_minutes", "last_plan", "task_titles",
            ),
            json.keys().asSequence().toSet(),
        )
        assertEquals(
            setOf("felt_control", "focus", "nights_sleep_delayed", "week_mood", "offline_satisfaction"),
            json.getJSONObject("checkin").keys().asSequence().toSet(),
        )
        val grid = json.getJSONArray("tagged_minutes_by_hour")
        assertEquals(7, grid.length())
        assertEquals(24, grid.getJSONArray(0).length())
    }

    @Test
    fun requestsCarryNoIdLocationOrRawEvent() {
        val bodies = listOf(sampleWeeklyReviewRequest().toJson(), SuggestionsRequest(listOf("gym"), 20).toJson())

        for (body in bodies) {
            for (forbidden in listOf("install", "user", "location", "latitude", "longitude", "package", "event", "timestamp")) {
                assertFalse("$forbidden in $body", body.contains(forbidden, ignoreCase = true))
            }
        }
    }

    @Test
    fun budgetOffAndNoPlanAreSentAsNull() {
        val json = JSONObject(sampleWeeklyReviewRequest(budgetMinutes = null, lastPlan = null).toJson())

        assertTrue(json.isNull("budget_minutes"))
        assertTrue(json.isNull("last_plan"))
    }

    @Test
    fun suggestionsBreakingTheLimitsAreRejected() {
        val valid = JSONObject(sampleBody(SUGGESTIONS_ENDPOINT))
        assertNotNull(SuggestionsResponse.parse(valid.toString()))

        assertNull(SuggestionsResponse.parse(valid.withFirstSuggestion("title", "x".repeat(61))))
        assertNull(SuggestionsResponse.parse(valid.withFirstSuggestion("description", "")))
        assertNull(SuggestionsResponse.parse(valid.withFirstSuggestion("duration_minutes", 4)))
        assertNull(SuggestionsResponse.parse(valid.toString(), maxMinutes = 10))
        assertNull(SuggestionsResponse.parse(JSONObject(valid.toString()).put("source", "gemini").toString()))
        val twoItems = JSONObject(valid.toString()).apply { getJSONArray("suggestions").remove(0) }
        assertNull(SuggestionsResponse.parse(twoItems.toString()))
        assertNull(SuggestionsResponse.parse("not json"))
    }

    @Test
    fun weeklyReviewBreakingTheLimitsIsRejected() {
        val valid = JSONObject(sampleBody(WEEKLY_REVIEW_ENDPOINT))

        assertNull(WeeklyReviewResponse.parse(valid.copyWith("summary", "x".repeat(281))))
        assertNull(WeeklyReviewResponse.parse(valid.copyWith("grid_insight", "x".repeat(201))))
        assertNull(WeeklyReviewResponse.parse(valid.copyWith("minutes_reclaimed", -1)))
        assertNull(WeeklyReviewResponse.parse(valid.copyWith("plans", org.json.JSONArray())))
        assertNull(WeeklyReviewResponse.parse(valid.copyWith("plans", org.json.JSONArray(List(4) { "plan" }))))
        assertNull(WeeklyReviewResponse.parse(valid.copyWith("plans", org.json.JSONArray(listOf("x".repeat(121))))))
        val longReason = JSONObject(valid.toString()).apply { getJSONObject("suggestion").put("reason", "x".repeat(161)) }
        assertNull(WeeklyReviewResponse.parse(longReason.toString()))
        assertNull(WeeklyReviewResponse.parse(JSONObject(valid.toString()).apply { remove("source") }.toString()))
    }

    private fun JSONObject.copyWith(key: String, value: Any): String = JSONObject(toString()).put(key, value).toString()

    private fun JSONObject.withFirstSuggestion(key: String, value: Any): String =
        JSONObject(toString()).apply { getJSONArray("suggestions").getJSONObject(0).put(key, value) }.toString()
}
