package com.example.wellness_phone.viewmodel

/** A one-shot snackbar message from [MapViewModel]. The screen turns it into text from resources. */
sealed interface MapMessage {
    /** Notices about the map itself wait until the Map tab is shown. */
    val mapOnly: Boolean get() = false

    /** The snackbar offers a Settings action, because only the app's settings can change this. */
    val opensSettings: Boolean get() = false

    data class TaskAdded(val title: String) : MapMessage
    data object TaskAlreadyListed : MapMessage
    data class TaskSaved(val title: String) : MapMessage
    data class TaskDeleted(val taskId: Long, val title: String) : MapMessage
    data class TaskCompleted(val title: String) : MapMessage
    data class TaskCompletedAfterDwell(val title: String, val dwellMillis: Long) : MapMessage
    data object CompletionNotSaved : MapMessage
    data object SpotUnusable : MapMessage
    data object PlaceGone : MapMessage

    data object LocationDenied : MapMessage
    data object LocationBlocked : MapMessage {
        override val opensSettings: Boolean get() = true
    }
    data object LocationNeeded : MapMessage
    data object LocationUnavailable : MapMessage
    data object FixInvalid : MapMessage
    data object FixTooOld : MapMessage
    data object AccuracyUnknown : MapMessage
    data class AccuracyLow(val meters: Int) : MapMessage
    data class TooFar(val distanceMeters: Double, val radiusMeters: Int) : MapMessage

    data object LoadFailed : MapMessage {
        override val mapOnly: Boolean get() = true
    }
    data class PlacesSkipped(val count: Int) : MapMessage {
        override val mapOnly: Boolean get() = true
    }
    data object PlacesUnreachable : MapMessage {
        override val mapOnly: Boolean get() = true
    }
    data object NoPlacesFound : MapMessage {
        override val mapOnly: Boolean get() = true
    }
}
