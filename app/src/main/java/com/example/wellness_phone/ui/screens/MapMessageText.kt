package com.example.wellness_phone.ui.screens

import android.content.res.Resources
import com.example.wellness_phone.R
import com.example.wellness_phone.util.formatDistance
import com.example.wellness_phone.util.formatDurationWords
import com.example.wellness_phone.viewmodel.MapMessage

fun MapMessage.text(resources: Resources): String = when (this) {
    is MapMessage.TaskAdded -> resources.getString(R.string.map_msg_task_added, title)
    MapMessage.TaskAlreadyListed -> resources.getString(R.string.map_msg_task_already_listed)
    is MapMessage.TaskSaved -> resources.getString(R.string.map_msg_task_saved, title)
    is MapMessage.TaskDeleted -> resources.getString(R.string.map_msg_task_deleted, title)
    is MapMessage.TaskCompleted -> resources.getString(R.string.map_msg_task_completed, title)
    is MapMessage.TaskCompletedAfterDwell ->
        resources.getString(R.string.map_msg_task_completed_after_dwell, title, formatDurationWords(dwellMillis))
    MapMessage.CompletionNotSaved -> resources.getString(R.string.map_msg_completion_not_saved)
    MapMessage.SpotUnusable -> resources.getString(R.string.map_msg_spot_unusable)
    MapMessage.PlaceGone -> resources.getString(R.string.map_msg_place_gone)
    MapMessage.LocationDenied -> resources.getString(R.string.map_msg_location_denied)
    MapMessage.LocationBlocked -> resources.getString(R.string.map_msg_location_blocked)
    MapMessage.LocationNeeded -> resources.getString(R.string.map_msg_location_needed)
    MapMessage.LocationUnavailable -> resources.getString(R.string.map_msg_location_unavailable)
    MapMessage.FixInvalid -> resources.getString(R.string.map_msg_fix_invalid)
    MapMessage.FixTooOld -> resources.getString(R.string.map_msg_fix_too_old)
    MapMessage.AccuracyUnknown -> resources.getString(R.string.map_msg_accuracy_unknown)
    is MapMessage.AccuracyLow -> resources.getString(R.string.map_msg_accuracy_low, meters)
    is MapMessage.TooFar -> resources.getString(R.string.map_msg_too_far, formatDistance(distanceMeters), radiusMeters)
    MapMessage.LoadFailed -> resources.getString(R.string.map_msg_load_failed)
    is MapMessage.PlacesSkipped -> resources.getQuantityString(R.plurals.map_msg_places_skipped, count, count)
    MapMessage.PlacesUnreachable -> resources.getString(R.string.map_msg_fallback_unreachable)
    MapMessage.NoPlacesFound -> resources.getString(R.string.map_msg_fallback_no_results)
}
