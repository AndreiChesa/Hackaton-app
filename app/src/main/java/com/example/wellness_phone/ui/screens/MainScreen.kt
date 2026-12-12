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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wellness_phone.ui.components.NeonBottomBar
import com.example.wellness_phone.ui.home.DuskHourHeader
import com.example.wellness_phone.ui.profile.ProfileRoute
import com.example.wellness_phone.ui.streak.StreakRoute
import com.example.wellness_phone.ui.theme.MapBackground
import com.example.wellness_phone.ui.theme.SheetBackground
import com.example.wellness_phone.viewmodel.MainTab
import com.example.wellness_phone.viewmodel.MainViewModel
import com.example.wellness_phone.viewmodel.MapViewModel
import com.example.wellness_phone.viewmodel.TasksViewModel

private const val TAB_SLIDE_MS = 350

/**
 * Main screen with 3 tabs (Tasks, Map, Profile) in a horizontal pager.
 * All tabs stay composed so the map camera does not reload when switching tabs;
 * swipe is disabled so horizontal gestures belong to map pan/zoom.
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

    LaunchedEffect(selectedTab) {
        pagerState.animateScrollToPage(
            page = selectedTab.ordinal,
            animationSpec = tween(TAB_SLIDE_MS, easing = FastOutSlowInEasing),
        )
    }

    LaunchedEffect(mapState.message) {
        mapState.message?.let {
            snackbarHostState.showSnackbar(it)
            mapViewModel.onMessageShown()
        }
    }

    BackHandler(enabled = mainViewModel.handlesBack) { mainViewModel.onBackPressed() }

    Scaffold(
        containerColor = MapBackground,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(snackbarData = data, containerColor = SheetBackground, contentColor = Color.White)
            }
        },
        bottomBar = { NeonBottomBar(selectedTab = selectedTab, onTabSelected = mainViewModel::onTabSelected) },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            beyondViewportPageCount = MainTab.entries.size - 1,
            key = { MainTab.entries[it].name },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) { page ->
            Box(Modifier.focusOnlyWhenVisible(visible = page == selectedTab.ordinal)) {
                when (MainTab.entries[page]) {
                    MainTab.TASKS -> TasksScreen(
                        state = mapState,
                        header = {
                            DuskHourHeader()
                            StreakRoute()
                        },
                        suggestions = tasksState.suggestions,
                        onAddSuggestion = tasksViewModel::addSuggestion,
                        onAddTask = mapViewModel::addUserTask,
                        onEditTask = mapViewModel::editUserTask,
                        onMarkDone = mapViewModel::completeUserTaskManually,
                        onArchiveTask = mapViewModel::archiveUserTask,
                        onOpenOnMap = { taskId ->
                            mapViewModel.focusOnTask(taskId)
                            mainViewModel.onTaskOpened()
                        },
                    )
                    MainTab.MAP -> MapScreen(
                        viewModel = mapViewModel,
                        isActive = selectedTab == MainTab.MAP && pagerState.settledPage == MainTab.MAP.ordinal,
                    )
                    MainTab.PROFILE -> ProfileRoute(
                        modifier = Modifier.safeDrawingPadding(),
                        isActive = selectedTab == MainTab.PROFILE,
                    )
                }
            }
        }
    }
}

/** Prevents hidden pager pages from capturing initial hardware-keyboard focus. */
private fun Modifier.focusOnlyWhenVisible(visible: Boolean): Modifier =
    focusProperties { onEnter = { if (!visible) cancelFocusChange() } }
        .focusGroup()
