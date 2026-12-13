package com.example.wellness_phone.ui.profile

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.wellness_phone.AppContainer
import com.example.wellness_phone.BuildConfig
import com.example.wellness_phone.MainActivity
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.backend.weekStartOf
import com.example.wellness_phone.data.SettingsRepository
import com.example.wellness_phone.data.WeeklyCheckInEntity
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.detection.RiskGrid
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.monitor.MonitorStarter
import com.example.wellness_phone.monitor.hasUsageAccess
import com.example.wellness_phone.ui.home.rememberRiskGridInputs
import com.example.wellness_phone.ui.navigation.ReselectEffect
import com.example.wellness_phone.ui.onboarding.PermissionKind
import com.example.wellness_phone.ui.onboarding.grantedPermissions
import com.example.wellness_phone.ui.onboarding.openSettingsScreen
import com.example.wellness_phone.ui.review.WeeklyReviewScreen
import com.example.wellness_phone.ui.screens.PreferencesScreen
import com.example.wellness_phone.winddown.SystemGrayscale
import com.example.wellness_phone.winddown.stillOnFixIntent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

private const val TAG = "Profile"

// Writes run in the app scope, like the pause screen's, so they finish even if the tab is left right after a tap.
// isActive: the tab shell keeps hidden tabs composed, so Back is only taken while Profile is the shown tab.
// reselects: bumped when the shown Profile tab is tapped again; it closes any sub-screen and scrolls to the top.
// onSubScreenChanged: the tab shell turns swiping off while a sub-screen is open, so unsaved edits are not left behind.
@Composable
fun ProfileRoute(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    reselects: Int = 0,
    onSubScreenChanged: (Boolean) -> Unit = {},
) {
    var page by rememberSaveable { mutableStateOf<ProfilePage?>(null) }
    val subScreenOpen = page != null
    LaunchedEffect(subScreenOpen) { onSubScreenChanged(subScreenOpen) }
    // Hoisted above the sub-screens, with everything Profile loads, so closing one returns to the same place.
    val scrollState = rememberScrollState()
    val state = rememberProfileState()
    ReselectEffect(reselects) {
        page = null
        scrollState.animateScrollTo(0)
    }
    val openPage = page
    if (openPage != null) {
        ProfilePageContent(openPage, state, isActive, modifier) { page = null }
        return
    }
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    ProfileScreen(state, rememberProfileActions(state) { page = it }, modifier, scrollState)
}

@Composable
private fun ProfilePageContent(page: ProfilePage, state: ProfileState?, isActive: Boolean, modifier: Modifier, close: () -> Unit) {
    val container = LocalContext.current.appContainer
    val context = LocalContext.current
    // The interests editor and the weekly review ask about unsaved changes first, so they handle Back themselves.
    BackHandler(enabled = isActive && page != ProfilePage.INTERESTS && page != ProfilePage.WEEKLY_REVIEW, onBack = close)
    when (page) {
        ProfilePage.INTERESTS -> PreferencesScreen(onClose = close, backEnabled = isActive, modifier = modifier)
        ProfilePage.WEEKLY_REVIEW -> Box(modifier) { WeeklyReviewScreen(onDone = close, isActive = isActive) }
        ProfilePage.CHOSEN_APPS -> ChosenAppsScreen(onBack = close, modifier = modifier)
        ProfilePage.BEDTIME -> state?.let {
            BedtimeScreen(it.windDownTime, onPick = { time -> saveWindDown(container, context, time) }, onBack = close, modifier = modifier)
        }
        ProfilePage.PERMISSIONS -> state?.let {
            PermissionsScreen(it.grantedPermissions, rememberProfileActions(it) {}.onOpenPermission, onBack = close, modifier = modifier)
        }
        ProfilePage.ABOUT -> state?.let {
            val demoControls = remember { demoControlsIntent(context) }
            AboutScreen(
                it.versionName,
                rememberProfileActions(it) {}.onDeleteAll,
                onBack = close,
                modifier = modifier,
                onVersionHeld = demoControls?.let { intent -> { context.startActivity(intent) } },
            )
        }
    }
}

@Composable
private fun rememberProfileState(): ProfileState? {
    val context = LocalContext.current
    val container = context.appContainer
    // The same week the review screen saves the check-in for.
    val weekStart = remember { weekStartOf(container.clock.instant(), container.clock.zone) }
    val settingsFlow = remember { container.settingsRepository.observeSettings() }
    val appsFlow = remember { container.settingsRepository.observeTaggedApps() }
    val checkInDoneFlow = remember { container.streakRepository.observeCheckIns().map { isCheckInDone(it, weekStart) } }
    val settings by settingsFlow.collectAsState(initial = null)
    val apps by appsFlow.collectAsState(initial = null)
    val checkInDone by checkInDoneFlow.collectAsState(initial = false)
    val grid by produceState<RiskGrid?>(null, rememberRiskGridInputs()) { value = readGridOrEmpty(container) }
    val windDown by produceState<LocalTime?>(null, settings?.windDownTime) { value = container.nudgeSettings.current().windDown }
    val resumes = rememberResumeCount()
    val granted = remember(resumes) { grantedPermissions(context) }
    val canWriteSecure = remember(resumes) { SystemGrayscale(context).canWrite() }
    LaunchedEffect(resumes) { container.appScope.launch { checkWindDownIfMonitoring(container, context) } }
    val stillOn by container.windDown.stillOn.collectAsState()
    val windows = remember(grid) { grid?.let(::topRiskyWindows).orEmpty() }
    return ProfileState(
        settings = settings ?: return null,
        grid = grid ?: return null,
        windows = windows,
        windDownTime = windDown ?: return null,
        weeklyCheckInDone = checkInDone,
        chosenApps = apps?.map { it.label } ?: return null,
        grantedPermissions = granted,
        windDownReach = windDownReach(PermissionKind.DO_NOT_DISTURB in granted, canWriteSecure, stillOn),
        stillOn = stillOn,
        versionName = BuildConfig.VERSION_NAME,
    )
}

// Coming back from a settings screen is the only signal that a permission changed.
@Composable
private fun rememberResumeCount(): Int {
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    return resumes
}

// A failed read shows an empty grid rather than taking the whole Profile down.
private suspend fun readGridOrEmpty(container: AppContainer): RiskGrid = try {
    container.learnedRiskyWindows.grid()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failed: Exception) {
    Log.w(TAG, "Usage grid not read", failed)
    RiskGrid()
}

@Composable
private fun rememberProfileActions(state: ProfileState, open: (ProfilePage) -> Unit): ProfileActions {
    val context = LocalContext.current
    val container = context.appContainer
    return ProfileActions(
        onSwitch = { feature, on -> container.appScope.launch { saveSwitchAndApply(container, context, feature, on) } },
        onOpen = open,
        onOpenPermission = { kind ->
            openSettingsScreen(context, profileSettingsIntent(context, kind, kind in state.grantedPermissions))
        },
        onFixStillOn = { openSettingsScreen(context, stillOnFixIntent(it)) },
        onDeleteAll = { deleteEverythingAndRestart(context.applicationContext) },
    )
}

fun isCheckInDone(checkIns: List<WeeklyCheckInEntity>, weekStart: LocalDate): Boolean =
    checkIns.any { it.weekStart == weekStart.toString() }

suspend fun saveSwitch(settings: SettingsRepository, feature: Feature, on: Boolean) {
    settings.updateSettings { it.withFeature(feature, on) }
}

private suspend fun saveSwitchAndApply(container: AppContainer, context: Context, feature: Feature, on: Boolean) {
    saveSwitch(container.settingsRepository, feature, on)
    if (feature in WIND_DOWN_FEATURES) updateWindDownIfMonitoring(container, context)
}

private fun saveWindDown(container: AppContainer, context: Context, windDown: LocalTime) {
    container.appScope.launch {
        container.settingsRepository.updateSettings { it.copy(windDownTime = windDown.format(CLOCK_TIME_FORMAT)) }
        updateWindDownIfMonitoring(container, context)
    }
}

// Only while the monitor can run: its loop is what later lifts a gray screen this call turns on.
private suspend fun updateWindDownIfMonitoring(container: AppContainer, context: Context) {
    if (hasUsageAccess(context)) container.windDown.update()
}

// Back in the app, often from the settings screen where a permission changed: the rules are switched again at once.
private suspend fun checkWindDownIfMonitoring(container: AppContainer, context: Context) {
    if (hasUsageAccess(context)) container.windDown.checkNow()
}

// The monitor stops first and the screen is put back before the preferences holding the saved grayscale are cleared.
private fun deleteEverythingAndRestart(context: Context) {
    val container = context.appContainer
    container.appScope.launch {
        MonitorStarter.stop(context)
        container.windDown.restore()
        deleteAllData(container.database, appPreferenceFiles(context), container.settingsRepository)
        container.demoMode.forgetAfterDataDeleted()
        clearMapTileCache(context)
        withContext(Dispatchers.Main) { restartApp(context) }
    }
}

// A new task drops the old screen and its onboarding state, so onboarding starts from the first step.
private fun restartApp(context: Context) {
    val launch = Intent(context, MainActivity::class.java)
    context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
}
