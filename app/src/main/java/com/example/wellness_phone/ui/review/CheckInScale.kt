package com.example.wellness_phone.ui.review

// Five buttons still fit a phone at 48 dp each; a longer scale (0 to 7 evenings) wraps into two rows.
private const val MAX_SCALE_BUTTONS_PER_ROW = 5

enum class ScaleEnd { LOW, HIGH }

fun scaleRows(range: IntRange): List<List<Int>> {
    val values = range.toList()
    if (values.size <= MAX_SCALE_BUTTONS_PER_ROW) return listOf(values)
    return values.chunked((values.size + 1) / 2)
}

/** Which end label belongs to [value], so a screen reader hears "1 of 5, Not at all". */
fun scaleEnd(value: Int, range: IntRange): ScaleEnd? = when (value) {
    range.first -> ScaleEnd.LOW
    range.last -> ScaleEnd.HIGH
    else -> null
}

/** Leaving with answers that are not saved yet asks first; after submitting, the check-in is already saved. */
fun shouldConfirmDiscard(state: WeeklyReviewState): Boolean =
    state.step == ReviewStep.CHECK_IN && state.answers.isNotEmpty()
