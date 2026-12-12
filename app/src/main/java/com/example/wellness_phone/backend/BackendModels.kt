package com.example.wellness_phone.backend

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// Shapes and limits from docs/api.md in AndreiChesa/Hackaton ("AI endpoints").
object ContractLimits {
    const val MIN_AVAILABLE_MINUTES = 5
    const val MAX_AVAILABLE_MINUTES = 120
    const val SUGGESTION_COUNT = 3
    const val SUGGESTION_TITLE_MAX = 60
    const val SUGGESTION_DESCRIPTION_MAX = 120
    const val MIN_SUGGESTION_MINUTES = 5
    const val MAX_INTERESTS = 10
    const val INTEREST_MAX = 40
    const val MAX_TASKS_DONE = 500
    const val MAX_CELL_MINUTES = 60
    const val MAX_DAY_MINUTES = 1440
    const val DAYS_IN_WEEK = 7
    const val HOURS_IN_DAY = 24
    const val LAST_PLAN_MAX = 160
    const val MAX_TASK_TITLES = 5
    const val TASK_TITLE_MAX = 60
    const val SUMMARY_MAX = 280
    const val GRID_INSIGHT_MAX = 200
    const val REVIEW_SUGGESTION_TEXT_MAX = 120
    const val REVIEW_SUGGESTION_REASON_MAX = 160
    const val MAX_PLANS = 3
    const val PLAN_MAX = 120
}

enum class ResponseSource(val wire: String) { AI("ai"), FALLBACK("fallback") }

data class SuggestionsRequest(val interests: List<String>, val availableMinutes: Int) {
    fun toJson(): String = JSONObject()
        .put("interests", JSONArray(interests))
        .put("available_minutes", availableMinutes)
        .toString()
}

data class Suggestion(val title: String, val durationMinutes: Int, val description: String)

data class SuggestionsResponse(val suggestions: List<Suggestion>, val source: ResponseSource) {
    fun toJson(): String = JSONObject()
        .put("suggestions", JSONArray(suggestions.map(::suggestionJson)))
        .put("source", source.wire)
        .toString()

    companion object {
        // Null when the body breaks the contract; maxMinutes is the request's available_minutes.
        fun parse(body: String, maxMinutes: Int = ContractLimits.MAX_AVAILABLE_MINUTES): SuggestionsResponse? =
            parseOrNull { parseSuggestions(JSONObject(body), maxMinutes) }
    }
}

// Keys follow the contract; the check-in columns in Room are mapped in checkInFrom().
data class CheckIn(
    val feltControl: Int,
    val focus: Int,
    val nightsSleepDelayed: Int,
    val weekMood: Int,
    val offlineSatisfaction: Int,
)

data class WeeklyReviewRequest(
    val checkIn: CheckIn,
    val tasksDone: Int,
    val taggedMinutesByHour: List<List<Int>>,
    val baselineMinutesPerDay: Int,
    val daysCounted: Int,
    val budgetMinutes: Int?,
    val lastPlan: String?,
    val taskTitles: List<String>,
) {
    fun toJson(): String = JSONObject()
        .put("checkin", checkInJson(checkIn))
        .put("tasks_done", tasksDone)
        .put("tagged_minutes_by_hour", JSONArray(taggedMinutesByHour.map { JSONArray(it) }))
        .put("baseline_minutes_per_day", baselineMinutesPerDay)
        .put("days_counted", daysCounted)
        .put("budget_minutes", budgetMinutes ?: JSONObject.NULL)
        .put("last_plan", lastPlan ?: JSONObject.NULL)
        .put("task_titles", JSONArray(taskTitles))
        .toString()
}

data class ReviewSuggestion(val text: String, val reason: String)

data class WeeklyReviewResponse(
    val summary: String,
    val gridInsight: String,
    val minutesReclaimed: Int,
    val suggestion: ReviewSuggestion,
    val plans: List<String>,
    val source: ResponseSource,
) {
    fun toJson(): String = JSONObject()
        .put("summary", summary)
        .put("grid_insight", gridInsight)
        .put("minutes_reclaimed", minutesReclaimed)
        .put("suggestion", JSONObject().put("text", suggestion.text).put("reason", suggestion.reason))
        .put("plans", JSONArray(plans))
        .put("source", source.wire)
        .toString()

    companion object {
        fun parse(body: String): WeeklyReviewResponse? = parseOrNull { parseWeeklyReview(JSONObject(body)) }
    }
}

private class ContractViolation(message: String) : Exception(message)

private fun <T> parseOrNull(parse: () -> T): T? = try {
    parse()
} catch (_: JSONException) {
    null
} catch (_: ContractViolation) {
    null
}

private fun check(ok: Boolean, what: String) {
    if (!ok) throw ContractViolation(what)
}

private fun JSONObject.text(key: String, maxLength: Int): String {
    val value = getString(key)
    check(value.length in 1..maxLength, key)
    return value
}

private fun JSONObject.source(): ResponseSource =
    ResponseSource.entries.firstOrNull { it.wire == getString("source") } ?: throw ContractViolation("source")

private fun JSONArray.strings(maxLength: Int): List<String> = List(length()) { index ->
    getString(index).also { check(it.length in 1..maxLength, "list item") }
}

private fun parseSuggestions(json: JSONObject, maxMinutes: Int): SuggestionsResponse {
    val items = json.getJSONArray("suggestions")
    check(items.length() == ContractLimits.SUGGESTION_COUNT, "suggestions count")
    val suggestions = List(items.length()) { parseSuggestion(items.getJSONObject(it), maxMinutes) }
    return SuggestionsResponse(suggestions, json.source())
}

private fun parseSuggestion(json: JSONObject, maxMinutes: Int): Suggestion {
    val minutes = json.getInt("duration_minutes")
    check(minutes in ContractLimits.MIN_SUGGESTION_MINUTES..maxMinutes, "duration_minutes")
    return Suggestion(
        title = json.text("title", ContractLimits.SUGGESTION_TITLE_MAX),
        durationMinutes = minutes,
        description = json.text("description", ContractLimits.SUGGESTION_DESCRIPTION_MAX),
    )
}

private fun parseWeeklyReview(json: JSONObject): WeeklyReviewResponse {
    val minutesReclaimed = json.getInt("minutes_reclaimed")
    check(minutesReclaimed >= 0, "minutes_reclaimed")
    val plans = json.getJSONArray("plans").strings(ContractLimits.PLAN_MAX)
    check(plans.size in 1..ContractLimits.MAX_PLANS, "plans count")
    val suggestion = json.getJSONObject("suggestion")
    return WeeklyReviewResponse(
        summary = json.text("summary", ContractLimits.SUMMARY_MAX),
        gridInsight = json.text("grid_insight", ContractLimits.GRID_INSIGHT_MAX),
        minutesReclaimed = minutesReclaimed,
        suggestion = ReviewSuggestion(
            text = suggestion.text("text", ContractLimits.REVIEW_SUGGESTION_TEXT_MAX),
            reason = suggestion.text("reason", ContractLimits.REVIEW_SUGGESTION_REASON_MAX),
        ),
        plans = plans,
        source = json.source(),
    )
}

private fun suggestionJson(suggestion: Suggestion): JSONObject = JSONObject()
    .put("title", suggestion.title)
    .put("duration_minutes", suggestion.durationMinutes)
    .put("description", suggestion.description)

private fun checkInJson(checkIn: CheckIn): JSONObject = JSONObject()
    .put("felt_control", checkIn.feltControl)
    .put("focus", checkIn.focus)
    .put("nights_sleep_delayed", checkIn.nightsSleepDelayed)
    .put("week_mood", checkIn.weekMood)
    .put("offline_satisfaction", checkIn.offlineSatisfaction)
