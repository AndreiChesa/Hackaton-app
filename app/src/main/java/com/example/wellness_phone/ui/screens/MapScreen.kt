package com.example.wellness_phone.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wellness_phone.BuildConfig
import com.example.wellness_phone.ui.components.DwellBanner
import com.example.wellness_phone.ui.components.DwellModeChip
import com.example.wellness_phone.ui.components.QuestBottomSheet
import com.example.wellness_phone.ui.components.QuestProgressBadge
import com.example.wellness_phone.ui.components.QuestMap
import com.example.wellness_phone.ui.components.RecenterButton
import com.example.wellness_phone.ui.components.RetryCard
import com.example.wellness_phone.ui.components.rememberQuestMapState
import com.example.wellness_phone.ui.theme.MapBackground
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonMagenta
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.viewmodel.LocationPermissionStatus
import com.example.wellness_phone.viewmodel.MapViewModel

private val LocationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private const val TASK_FOCUS_ZOOM = 16.0

/**
 * Tab-ul Hartă. [viewModel] vine din MainScreen (comun cu tab-ul Task-uri), ca starea să nu se
 * piardă la schimbarea tab-ului. [isActive] = tab-ul e vizibil; bottom sheet-ul apare doar atunci.
 */
@Composable
fun MapScreen(
    viewModel: MapViewModel,
    isActive: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val mapState = rememberQuestMapState()
    val snackbarHostState = remember { SnackbarHostState() }
    val mapsKey = BuildConfig.AZURE_MAPS_KEY

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results -> viewModel.onLocationPermissionResult(results.values.any { it }) }

    LaunchedEffect(Unit) {
        when {
            hasLocationPermission(context) -> viewModel.onLocationPermissionResult(true)
            state.locationPermission == LocationPermissionStatus.NOT_REQUESTED ->
                permissionLauncher.launch(LocationPermissions)
        }
    }

    LifecycleStartEffect(viewModel) {
        viewModel.onScreenVisibilityChanged(true)
        onStopOrDispose { viewModel.onScreenVisibilityChanged(false) }
    }

    // Apăsare pe un task din tab-ul Task-uri: camera se mută pe quest (chiar în timpul animației de slide).
    LaunchedEffect(state.cameraFocus) {
        state.cameraFocus?.let {
            mapState.animateTo(it.target, TASK_FOCUS_ZOOM)
            viewModel.onCameraFocusHandled()
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MapBackground),
    ) {
        QuestMap(
            quests = state.quests,
            selectedQuestId = state.selectedQuestId,
            userLocation = state.userLocation,
            subscriptionKey = mapsKey,
            mapState = mapState,
            onQuestClick = viewModel::onQuestSelected,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    QuestProgressBadge(completed = state.completedCount, total = state.quests.size)
                    Spacer(Modifier.weight(1f))
                    DwellModeChip(mode = state.dwellMode, onToggle = viewModel::onDwellModeToggled)
                }
                val dwellQuest = state.dwellQuest
                val dwell = state.dwell
                if (dwellQuest != null && dwell != null) {
                    DwellBanner(gymName = dwellQuest.title, progress = dwell)
                }
                if (mapsKey.isBlank()) {
                    Text(
                        text = "Lipsește AZURE_MAPS_KEY din local.properties",
                        color = NeonMagenta,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .background(SheetBackground)
                            .padding(8.dp),
                    )
                }
            }

            when {
                state.isLoading -> CircularProgressIndicator(color = NeonCyan, modifier = Modifier.align(Alignment.Center))
                state.loadFailed -> RetryCard(onRetry = viewModel::loadQuests, modifier = Modifier.align(Alignment.Center))
            }

            state.userLocation?.let { location ->
                RecenterButton(
                    onClick = { mapState.animateTo(location) },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 72.dp),
            ) { data ->
                Snackbar(snackbarData = data, containerColor = SheetBackground, contentColor = Color.White)
            }
        }
    }

    state.selectedQuest?.takeIf { isActive }?.let { quest ->
        QuestBottomSheet(
            quest = quest,
            distanceMeters = state.distanceToSelectedMeters,
            isUserAtQuest = state.isUserAtSelectedQuest,
            dwell = state.selectedDwell,
            dwellMode = state.dwellMode,
            onDismiss = viewModel::onQuestDismissed,
        )
    }
}

private fun hasLocationPermission(context: Context): Boolean =
    LocationPermissions.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
