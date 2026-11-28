package com.songlib.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.weight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import com.songlib.core.common.utils.Routes
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.data.repos.ThemeRepo
import com.songlib.feature.home.viewmodel.HomeViewModel
import com.songlib.viewmodel.MainViewModel

// Hosts app routes and selects the adaptive detail layout for wide windows.
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    themeRepo: ThemeRepo,
    prefsRepo: PrefsRepo,
    mainViewModel: MainViewModel,
    onSignInRequest: (
        callback: (googleId: String, email: String, name: String, photo: String) -> Unit,
        onError: (message: String) -> Unit,
    ) -> Unit,
) {
    val isReady by mainViewModel.isReady.collectAsState()
    val destination by mainViewModel.destination.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    var expandedRoute by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(backStackEntry) { expandedRoute = null }
    if (!isReady) return

    val startDestination = when (destination) {
        is MainViewModel.Destination.Selection -> Routes.SELECTION
        is MainViewModel.Destination.Home -> Routes.HOME
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val adaptiveState = AdaptiveNavigationState(
            isWideWindow = maxWidth >= 600.dp,
            expandedRoute = expandedRoute,
            onToggle = { route ->
                expandedRoute = if (expandedRoute == route) null else route
            },
        )
        val currentRoute = backStackEntry?.destination?.route
        val showNavigationRail = adaptiveState.isWideWindow && currentRoute != null &&
            currentRoute in setOf(
                Routes.HOME,
                Routes.PRESENT,
                Routes.LISTING,
                Routes.DRAFTS,
                Routes.DRAFT_PRESENT,
                Routes.HISTORY,
                Routes.SETTINGS,
            ) && expandedRoute != currentRoute

        Row(Modifier.fillMaxSize()) {
            if (showNavigationRail && currentRoute != null) {
                val originRoute = remember(backStackEntry, currentRoute) {
                    resolveAdaptiveOrigin(navController, currentRoute)
                }
                val homeEntry = remember(navController) {
                    navController.getBackStackEntry(Routes.HOME)
                }
                val homeViewModel: HomeViewModel = hiltViewModel(homeEntry)
                PrimaryNavigationRail(
                    navController = navController,
                    currentRoute = currentRoute,
                    originRoute = originRoute,
                    homeViewModel = homeViewModel,
                )
            }
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.weight(1f).fillMaxSize(),
            ) {
                homeAndPresenterGraph(navController, prefsRepo, adaptiveState)
                secondaryNavigationGraph(
                    navController = navController,
                    themeRepo = themeRepo,
                    prefsRepo = prefsRepo,
                    mainViewModel = mainViewModel,
                    onSignInRequest = onSignInRequest,
                )
            }
        }
    }
}
