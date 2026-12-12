package com.example.wellness_phone.spike

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.repository.pinHackathonAt
import kotlinx.coroutines.launch
import java.util.Locale

private val LocationPermissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

// Reads the phone's location once, like "My location" on the map, and puts the "Hackathon" place task there.
@Composable
fun PinHackathonButton(onResult: (String) -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val scope = rememberCoroutineScope()
    fun pinHere() {
        scope.launch {
            container.locationProvider.getCurrentLocation().fold(
                onSuccess = { fix -> onResult(pinnedMessage(fix.point, pinHackathonAt(container.tasksRepository, fix.point))) },
                onFailure = { onResult("Could not read the location. Turn location on and try again.") },
            )
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        if (results.values.any { it }) pinHere() else onResult("Location is not allowed, so the hackathon was not pinned.")
    }
    OutlinedButton(
        onClick = { if (hasLocationPermission(context)) pinHere() else permissionLauncher.launch(LocationPermissions) },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Pin the hackathon here") }
}

private fun pinnedMessage(point: GeoPoint, replaced: Boolean): String {
    val where = String.format(Locale.US, "%.5f, %.5f", point.latitude, point.longitude)
    val replacedNote = if (replaced) ", replacing the earlier pin" else ""
    return "\"Hackathon\" pinned at $where$replacedNote. It is on the Map tab and in Tasks."
}

private fun hasLocationPermission(context: Context): Boolean =
    LocationPermissions.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
