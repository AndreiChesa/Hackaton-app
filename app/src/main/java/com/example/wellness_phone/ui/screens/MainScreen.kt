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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wellness_phone.ui.components.NeonBottomBar
import com.example.wellness_phone.ui.theme.MapBackground
import com.example.wellness_phone.viewmodel.MainTab
import com.example.wellness_phone.viewmodel.MainViewModel
import com.example.wellness_phone.viewmodel.MapViewModel
import com.example.wellness_phone.viewmodel.PreferencesMode

private const val TAB_SLIDE_MS = 350

/**
 * Ecranul principal: 3 tab-uri (Task-uri, Hartă, Profil) cu slide orizontal între ele.
 *
 * Toate tab-urile rămân compuse (beyondViewportPageCount), deci harta, camera ei și GPS-ul nu se
 * reîncarcă la schimbarea tab-ului. MapViewModel e comun pentru Task-uri și Hartă.
 * Swipe-ul manual e oprit, ca să nu intre în conflict cu pan/zoom pe hartă: tab-urile se schimbă din bară.
 */
@Composable
fun MainScreen(
    mainViewModel: MainViewModel = viewModel(),
    mapViewModel: MapViewModel = viewModel(factory = MapViewModel.Factory),
) {
    val selectedTab by mainViewModel.selectedTab.collectAsStateWithLifecycle()
    val mapState by mapViewModel.uiState.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = selectedTab.ordinal) { MainTab.entries.size }

    LaunchedEffect(selectedTab) {
        pagerState.animateScrollToPage(
            page = selectedTab.ordinal,
            animationSpec = tween(TAB_SLIDE_MS, easing = FastOutSlowInEasing),
        )
    }

    BackHandler(enabled = mainViewModel.handlesBack) { mainViewModel.onBackPressed() }

    Scaffold(
        containerColor = MapBackground,
        contentWindowInsets = WindowInsets(0), // fiecare tab își tratează singur bara de status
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
                // Bara de jos a consumat deja insets-ul de navigare: tab-urile nu îl mai adaugă o dată.
                .consumeWindowInsets(innerPadding),
        ) { page ->
            Box(Modifier.focusOnlyWhenVisible(visible = page == selectedTab.ordinal)) {
                when (MainTab.entries[page]) {
                    MainTab.TASKS -> TasksScreen(
                        state = mapState,
                        onTaskClick = { questId ->
                            mapViewModel.focusOnQuest(questId)
                            mainViewModel.onTaskOpened()
                        },
                        onRetry = mapViewModel::loadQuests,
                    )
                    MainTab.MAP -> MapScreen(
                        viewModel = mapViewModel,
                        isActive = selectedTab == MainTab.MAP && pagerState.settledPage == MainTab.MAP.ordinal,
                    )
                    MainTab.PROFILE -> PreferencesScreen(mode = PreferencesMode.PROFILE)
                }
            }
        }
    }
}

/**
 * Tab-urile ascunse rămân compuse, dar nu pot primi focus. Altfel, cu o tastatură fizică (ex: emulatorul
 * folosit de pe laptop), Compose dă focus inițial primului element focusabil, chiar și dintr-un tab ascuns,
 * iar pager-ul derulează până la el: bara arăta „Profil”, dar pe ecran apărea harta.
 */
private fun Modifier.focusOnlyWhenVisible(visible: Boolean): Modifier =
    focusProperties { onEnter = { if (!visible) cancelFocusChange() } }
        .focusGroup()
