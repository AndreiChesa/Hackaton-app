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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wellness_phone.BuildConfig
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.ui.components.DwellBanner
import com.example.wellness_phone.ui.components.DwellModeChip
import com.example.wellness_phone.ui.components.QuestBottomSheet
import com.example.wellness_phone.ui.components.QuestMap
import com.example.wellness_phone.ui.components.QuestProgressBadge
import com.example.wellness_phone.ui.components.RecenterButton
import com.example.wellness_phone.ui.components.RetryCard
import com.example.wellness_phone.ui.components.TaskDialog
import com.example.wellness_phone.ui.components.rememberQuestMapState
import com.example.wellness_phone.ui.theme.MapCanvas
import com.example.wellness_phone.viewmodel.MapViewModel

private val LocationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private const val TASK_FOCUS_ZOOM = 16.0

private sealed interface PendingLocationAction {
    data object Recenter : PendingLocationAction
    data class ImHere(val questId: String) : PendingLocationAction
}

/** Map tab. Location is requested only when the user taps "I'm here" or "My location". */
@Composable
fun MapScreen(
    viewModel: MapViewModel,
    isActive: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapState = rememberQuestMapState()
    val mapsKey = BuildConfig.AZURE_MAPS_KEY

    var isLifecycleStarted by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<PendingLocationAction?>(null) }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var longPressPoint by remember { mutableStateOf<GeoPoint?>(null) }

    fun runLocationAction(action: PendingLocationAction) {
        when (action) {
            PendingLocationAction.Recenter -> viewModel.onRecenterClicked()
            is PendingLocationAction.ImHere -> viewModel.onImHereClicked(action.questId)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results.values.any { it }
        viewModel.onLocationPermissionResult(granted)
        val action = pendingAction
        pendingAction = null
        if (granted && action != null) {
            runLocationAction(action)
        }
    }

    fun requestWithPermission(action: PendingLocationAction) {
        if (hasLocationPermission(context)) {
            viewModel.onLocationPermissionResult(true)
            runLocationAction(action)
        } else {
            pendingAction = action
            showPermissionRationale = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isLifecycleStarted = true
                    if (hasLocationPermission(context)) {
                        viewModel.onLocationPermissionResult(true)
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (hasLocationPermission(context)) {
                        viewModel.onLocationPermissionResult(true)
                    }
                }
                Lifecycle.Event.ON_STOP -> isLifecycleStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onMapVisibilityChanged(false)
        }
    }

    LaunchedEffect(isLifecycleStarted, isActive) {
        viewModel.onMapVisibilityChanged(isLifecycleStarted && isActive)
    }

    LaunchedEffect(state.cameraFocus) {
        state.cameraFocus?.let {
            mapState.animateTo(it.target, TASK_FOCUS_ZOOM)
            viewModel.onCameraFocusHandled()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MapCanvas),
    ) {
        QuestMap(
            quests = state.quests,
            selectedQuestId = state.selectedQuestId,
            userLocation = state.userLocation,
            subscriptionKey = mapsKey,
            mapState = mapState,
            onQuestClick = viewModel::onQuestSelected,
            onMapLongPress = { longPressPoint = it },
            modifier = Modifier.fillMaxSize(),
        )
        // The tiles stay dark in both themes; a strip in the theme's surface keeps the status bar icons readable.
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.surface),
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
                    QuestProgressBadge(completed = state.completedPlaceTaskCount, total = state.totalPlaceTaskCount)
                    Spacer(Modifier.weight(1f))
                    if (state.isDebugBuild) {
                        DwellModeChip(mode = state.dwellMode, onToggle = viewModel::onDwellModeToggled)
                    }
                }
                val dwellQuest = state.dwellQuest
                val dwell = state.dwell
                if (state.isDebugBuild && dwellQuest != null && dwell != null) {
                    DwellBanner(gymName = dwellQuest.title, progress = dwell)
                }
                // The snackbar already tells users about the built-in list; this note is for developers.
                if (state.isDebugBuild && mapsKey.isBlank()) {
                    Text(
                        text = stringResource(R.string.map_missing_key),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.loadFailed -> RetryCard(onRetry = viewModel::loadQuests, modifier = Modifier.align(Alignment.Center))
            }

            RecenterButton(
                onClick = { requestWithPermission(PendingLocationAction.Recenter) },
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }

    longPressPoint?.let { point ->
        TaskDialog(
            dialogTitle = stringResource(R.string.map_long_press_dialog_title),
            confirmLabel = stringResource(R.string.add_pref_confirm),
            onConfirm = { title, duration ->
                longPressPoint = null
                viewModel.addTaskAtPoint(title, duration, point)
            },
            onDismiss = { longPressPoint = null },
        )
    }

    if (showPermissionRationale) {
        LocationPermissionDialog(
            onAllow = {
                showPermissionRationale = false
                permissionLauncher.launch(LocationPermissions)
            },
            onDismiss = {
                showPermissionRationale = false
                pendingAction = null
            },
        )
    }

    state.selectedQuest?.takeIf { isActive }?.let { quest ->
        QuestBottomSheet(
            quest = quest,
            isUserTask = state.isSelectedUserTask,
            distanceMeters = state.distanceToSelectedMeters,
            isUserAtQuest = state.isUserAtSelectedQuest,
            isCheckingLocation = state.isCheckingLocation,
            dwell = state.selectedDwell.takeIf { state.isDebugBuild },
            onAddAsTask = { viewModel.addPinAsTask(quest.id) },
            onImHere = { requestWithPermission(PendingLocationAction.ImHere(quest.id)) },
            onDismiss = viewModel::onQuestDismissed,
        )
    }
}

@Composable
private fun LocationPermissionDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.map_permission_rationale_title)) },
        text = { Text(stringResource(R.string.map_permission_rationale_body)) },
        confirmButton = {
            TextButton(onClick = onAllow) {
                Text(stringResource(R.string.map_permission_allow))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.map_permission_not_now))
            }
        },
    )
}

private fun hasLocationPermission(context: Context): Boolean =
    LocationPermissions.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
