package com.songlib.navigation

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import com.songlib.BuildConfig
import com.songlib.core.common.utils.Routes
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.data.repos.ThemeRepo
import com.songlib.legal.LegalAgreementScreen
import com.songlib.feature.home.viewmodel.HomeViewModel
import com.songlib.viewmodel.MainViewModel

// Hosts app routes and selects the adaptive detail layout for wide windows.
@SuppressLint("UnrememberedGetBackStackEntry")
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    themeRepo: ThemeRepo,
    prefsRepo: PrefsRepo,
    mainViewModel: MainViewModel,
    onExit: () -> Unit,
) {
    val isReady by mainViewModel.isReady.collectAsState()
    val destination by mainViewModel.destination.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    var expandedRoute by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(backStackEntry) { expandedRoute = null }
    if (!isReady) return

    if (destination is MainViewModel.Destination.LegalAgreement) {
        LegalAgreementScreen(
            onAccept = mainViewModel::acceptPrivacyPolicy,
            onDecline = onExit,
        )
        return
    }

    val startDestination = when (destination) {
        is MainViewModel.Destination.Selection -> Routes.SELECTION
        is MainViewModel.Destination.Home -> Routes.HOME
        is MainViewModel.Destination.LegalAgreement -> return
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
        val railHeaderHeight = with(LocalDensity.current) {
            WindowInsets.statusBars.getTop(this).toDp() + 64.dp
        }

        Row(Modifier.fillMaxSize()) {
            if (showNavigationRail && currentRoute != null) {
                val originRoute = remember(backStackEntry, currentRoute) {
                    resolveAdaptiveOrigin(navController, currentRoute)
                }
                val homeEntry = remember(navController) {
                    navController.getBackStackEntry(Routes.HOME)
                }
                val homeViewModel: HomeViewModel = hiltViewModel(homeEntry)
                Column(Modifier.width(NAVIGATION_RAIL_WIDTH).fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(railHeaderHeight)
                            .background(MaterialTheme.colorScheme.onPrimary),
                    )
                    PrimaryNavigationRail(
                        modifier = Modifier.weight(1f),
                        navController = navController,
                        currentRoute = currentRoute,
                        originRoute = originRoute,
                        homeViewModel = homeViewModel,
                    )
                }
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
                    showPrivacyPolicy = BuildConfig.REQUIRE_PRIVACY_AGREEMENT,
                )
            }
        }
    }
}
