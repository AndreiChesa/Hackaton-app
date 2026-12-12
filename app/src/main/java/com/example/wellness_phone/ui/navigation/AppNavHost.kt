package com.example.wellness_phone.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.wellness_phone.ui.screens.MainScreen
import com.example.wellness_phone.ui.screens.PreferencesScreen
import com.example.wellness_phone.ui.theme.MapBackground
import com.example.wellness_phone.viewmodel.AppViewModel
import com.example.wellness_phone.viewmodel.PreferencesMode
import com.example.wellness_phone.viewmodel.StartDestination

private object Routes {
    const val ONBOARDING = "onboarding"
    const val MAIN = "main"
}

private const val TRANSITION_MS = 300

/** Navigarea de nivel înalt: Onboarding (doar la prima pornire) → MainScreen cu cele 3 tab-uri. */
@Composable
fun AppNavHost(appViewModel: AppViewModel = viewModel(factory = AppViewModel.Factory)) {
    val startDestination by appViewModel.startDestination.collectAsStateWithLifecycle()

    when (val start = startDestination) {
        // Cât citim preferințele: același fundal ca restul aplicației, fără „flash”.
        null -> Box(Modifier.fillMaxSize().background(MapBackground))
        else -> AppNavGraph(
            startRoute = if (start == StartDestination.ONBOARDING) Routes.ONBOARDING else Routes.MAIN,
        )
    }
}

@Composable
private fun AppNavGraph(startRoute: String, navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = Modifier.fillMaxSize().background(MapBackground),
        enterTransition = { fadeIn(tween(TRANSITION_MS)) },
        exitTransition = { fadeOut(tween(TRANSITION_MS)) },
    ) {
        composable(Routes.ONBOARDING) {
            PreferencesScreen(
                mode = PreferencesMode.ONBOARDING,
                onDone = {
                    // MainScreen devine primul ecran: „Back” nu mai revine la onboarding.
                    navController.navigate(Routes.MAIN) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.MAIN) {
            MainScreen()
        }
    }
}
