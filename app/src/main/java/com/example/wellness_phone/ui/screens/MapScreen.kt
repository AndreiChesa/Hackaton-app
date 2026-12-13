package com.example.wellness_phone.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wellness_phone.BuildConfig
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.remote.AzureMapsConfig
import com.example.wellness_phone.ui.components.DwellBanner
import com.example.wellness_phone.ui.components.QuestBottomSheet
import com.example.wellness_phone.ui.components.QuestMap
import com.example.wellness_phone.ui.components.RecenterButton
import com.example.wellness_phone.ui.components.RetryCard
import com.example.wellness_phone.ui.components.TaskDialog
import com.example.wellness_phone.ui.components.rememberQuestMapState
import com.example.wellness_phone.ui.onboarding.appDetailsIntent
import com.example.wellness_phone.ui.onboarding.openSettingsScreen
import com.example.wellness_phone.ui.theme.Spacing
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

// Kept as text, so a rotation while the location dialog is open still knows what to do after Allow.
private const val RECENTER_KEY = "recenter"
// Keeps the map credit readable over light and dark tiles.
private const val CREDIT_BACKGROUND_ALPHA = 0.7f

private fun PendingLocationAction.toKey(): String = when (this) {
    PendingLocationAction.Recenter -> RECENTER_KEY
    is PendingLocationAction.ImHere -> questId
}

private fun pendingActionOf(key: String?): PendingLocationAction? = when (key) {
    null -> null
    RECENTER_KEY -> PendingLocationAction.Recenter
    else -> PendingLocationAction.ImHere(key)
}

private val GeoPointSaver = Saver<GeoPoint?, DoubleArray>(
    save = { point -> point?.let { doubleArrayOf(it.latitude, it.longitude) } },
    restore = { GeoPoint(it[0], it[1]) },
)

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
    var pendingActionKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showPermissionRationale by rememberSaveable { mutableStateOf(false) }
    var longPressPoint by rememberSaveable(stateSaver = GeoPointSaver) { mutableStateOf(null) }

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
        viewModel.onLocationPermissionResult(granted, blocked = !granted && isLocationPromptBlocked(context))
        val action = pendingActionOf(pendingActionKey)
        pendingActionKey = null
        if (granted && action != null) {
            runLocationAction(action)
        }
    }

    fun requestWithPermission(action: PendingLocationAction) {
        if (hasLocationPermission(context)) {
            viewModel.onLocationPermissionResult(true)
            runLocationAction(action)
        } else {
            pendingActionKey = action.toKey()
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
            .background(MaterialTheme.colorScheme.background),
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
        // A strip in the theme's surface keeps the status bar icons readable over the tiles. Padding, not a fixed
        // height, so it stays empty when the demo badge above already took the status bar.
        Box(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(Spacing.m),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(),
            ) {
                val dwellQuest = state.dwellQuest
                val dwell = state.dwell
                if (state.showDwellTools && dwellQuest != null && dwell != null) {
                    DwellBanner(gymName = dwellQuest.title, progress = dwell)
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
            MapCredit(mapsKey, Modifier.align(Alignment.BottomStart))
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
                pendingActionKey = null
            },
        )
    }

    state.selectedQuest?.takeIf { isActive }?.let { quest ->
        QuestBottomSheet(
            quest = quest,
            isUserTask = state.isSelectedUserTask,
            checkStatus = state.sheetStatus,
            isCheckingLocation = state.isCheckingLocation,
            dwell = state.selectedDwell.takeIf { state.showDwellTools },
            onAddAsTask = { viewModel.addPinAsTask(quest.id) },
            onImHere = { requestWithPermission(PendingLocationAction.ImHere(quest.id)) },
            onOpenSettings = { openSettingsScreen(context, appDetailsIntent(context)) },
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
        text = {
            Text(
                stringResource(R.string.map_permission_rationale_body),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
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

// Right after a refusal, no rationale means Android will not show its dialog again: only Settings can help.
private fun isLocationPromptBlocked(context: Context): Boolean {
    val activity = context.findActivity() ?: return false
    return LocationPermissions.none { activity.shouldShowRequestPermissionRationale(it) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun hasLocationPermission(context: Context): Boolean =
    LocationPermissions.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

// Always on screen: the tiles' licence asks for the credit to be visible, not only behind the map's (i).
@Composable
private fun MapCredit(mapsKey: String, modifier: Modifier = Modifier) {
    val source = AzureMapsConfig.tileSourceFor(mapsKey)
    Text(
        AzureMapsConfig.attributionFor(source),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = CREDIT_BACKGROUND_ALPHA), RoundedCornerShape(Spacing.xs))
            .padding(horizontal = Spacing.xs),
    )
}
