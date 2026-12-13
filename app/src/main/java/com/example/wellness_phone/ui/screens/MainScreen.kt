package com.example.wellness_phone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.components.MainTabBar
import com.example.wellness_phone.ui.home.DuskHourHeader
import com.example.wellness_phone.ui.home.UsualHoursLine
import com.example.wellness_phone.ui.onboarding.appDetailsIntent
import com.example.wellness_phone.ui.onboarding.openSettingsScreen
import com.example.wellness_phone.ui.profile.ProfileRoute
import com.example.wellness_phone.ui.review.WeeklyCheckInPrompt
import com.example.wellness_phone.ui.review.WithWeeklyReview
import com.example.wellness_phone.ui.streak.StreakRoute
import com.example.wellness_phone.viewmodel.MainTab
import com.example.wellness_phone.viewmodel.MainViewModel
import com.example.wellness_phone.viewmodel.MapMessage
import com.example.wellness_phone.viewmodel.MapViewModel
import com.example.wellness_phone.viewmodel.TasksViewModel
import com.example.wellness_phone.viewmodel.isTabSwipeEnabled

private const val TAB_SLIDE_MS = 350

/**
 * Main screen with 3 tabs (Tasks, Map, Profile) in a horizontal pager.
 * All tabs stay composed so the map camera does not reload when switching tabs.
 * A swipe moves between tabs; a drag on the map itself pans the map (see QuestMap).
 */
@Composable
fun MainScreen(
    mainViewModel: MainViewModel = viewModel(),
    mapViewModel: MapViewModel = viewModel(factory = MapViewModel.Factory),
    tasksViewModel: TasksViewModel = viewModel(factory = TasksViewModel.Factory),
) {
    val selectedTab by mainViewModel.selectedTab.collectAsStateWithLifecycle()
    val mapState by mapViewModel.uiState.collectAsStateWithLifecycle()
    val tasksState by tasksViewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = selectedTab.ordinal) { MainTab.entries.size }
    val snackbarHostState = remember { SnackbarHostState() }
    var profileSubScreenOpen by remember { mutableStateOf(false) }

    var tapSlidesRunning by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedTab) {
        tapSlidesRunning++
        try {
            pagerState.animateScrollToPage(
                page = selectedTab.ordinal,
                animationSpec = tween(TAB_SLIDE_MS, easing = FastOutSlowInEasing),
            )
        } finally {
            tapSlidesRunning--
        }
    }
    // Only a swipe changes the tab here: a slide cut short by a second tap must not select the page it stopped on.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (tapSlidesRunning == 0) mainViewModel.onPageSettled(page)
        }
    }

    // A notice about the map itself waits until the Map tab is shown.
    val shownMessage = mapState.message?.takeIf { !it.mapOnly || selectedTab == MainTab.MAP }
    val context = LocalContext.current
    val resources = LocalResources.current
    val settingsLabel = stringResource(R.string.map_msg_location_settings)
    val undoLabel = stringResource(R.string.map_msg_undo)
    LaunchedEffect(shownMessage) {
        val message = shownMessage ?: return@LaunchedEffect
        val deleted = message as? MapMessage.TaskDeleted
        val result = snackbarHostState.showSnackbar(
            message = message.text(resources),
            actionLabel = if (deleted != null) undoLabel else settingsLabel.takeIf { message.opensSettings },
            withDismissAction = message.opensSettings,
            duration = message.snackbarDuration(),
        )
        mapViewModel.onMessageShown()
        if (result != SnackbarResult.ActionPerformed) return@LaunchedEffect
        if (deleted != null) mapViewModel.restoreUserTask(deleted.taskId) else openSettingsScreen(context, appDetailsIntent(context))
    }

    BackHandler(enabled = mainViewModel.handlesBack) { mainViewModel.onBackPressed() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = { MainTabBar(selectedTab = selectedTab, onTabSelected = mainViewModel::onTabSelected) },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = isTabSwipeEnabled(selectedTab, profileSubScreenOpen),
            beyondViewportPageCount = MainTab.entries.size - 1,
            key = { MainTab.entries[it].name },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) { page ->
            Box(Modifier.focusOnlyWhenVisible(visible = page == selectedTab.ordinal)) {
                when (MainTab.entries[page]) {
                    MainTab.TASKS -> WithWeeklyReview(isActive = selectedTab == MainTab.TASKS) { openReview ->
                        TasksScreen(
                            state = mapState,
                            header = {
                                DuskHourHeader()
                                UsualHoursLine(onOpen = { mainViewModel.onTabSelected(MainTab.PROFILE) })
                                WeeklyCheckInPrompt(onOpen = openReview)
                            },
                            summary = { StreakRoute() },
                            focusTaskId = mainViewModel.taskToFocus.collectAsStateWithLifecycle().value,
                            onTaskFocused = mainViewModel::onTaskFocused,
                            suggestions = tasksState.suggestions,
                            onAddSuggestion = tasksViewModel::addSuggestion,
                            onAddTask = { title, minutes -> mapViewModel.addUserTask(title, minutes, mainViewModel::focusTask) },
                            onEditTask = mapViewModel::editUserTask,
                            onMarkDone = mapViewModel::completeUserTaskManually,
                            onArchiveTask = mapViewModel::archiveUserTask,
                            onOpenOnMap = { taskId ->
                                mapViewModel.focusOnTask(taskId)
                                mainViewModel.onTaskOpened()
                            },
                            reselects = mainViewModel.tasksReselects.collectAsStateWithLifecycle().value,
                        )
                    }
                    MainTab.MAP -> MapScreen(
                        viewModel = mapViewModel,
                        isActive = selectedTab == MainTab.MAP && pagerState.settledPage == MainTab.MAP.ordinal,
                    )
                    MainTab.PROFILE -> ProfileRoute(
                        modifier = Modifier.safeDrawingPadding(),
                        isActive = selectedTab == MainTab.PROFILE,
                        reselects = mainViewModel.profileReselects.collectAsStateWithLifecycle().value,
                        onSubScreenChanged = { profileSubScreenOpen = it },
                    )
                }
            }
        }
    }
}

// Settings stays until dismissed; Undo stays long enough to reach.
private fun MapMessage.snackbarDuration(): SnackbarDuration = when {
    opensSettings -> SnackbarDuration.Indefinite
    this is MapMessage.TaskDeleted -> SnackbarDuration.Long
    else -> SnackbarDuration.Short
}

/** Prevents hidden pager pages from capturing initial hardware-keyboard focus. */
private fun Modifier.focusOnlyWhenVisible(visible: Boolean): Modifier =
    focusProperties { onEnter = { if (!visible) cancelFocusChange() } }
        .focusGroup()
