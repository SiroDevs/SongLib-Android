package com.songlib.navigation

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.songlib.core.common.utils.Routes
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.database.model.ListingUi
import com.songlib.feature.drafts.list.view.DraftsScreen
import com.songlib.feature.drafts.list.viewmodel.DraftsViewModel
import com.songlib.feature.home.view.screen.HomeScreen
import com.songlib.feature.home.viewmodel.HomeViewModel
import com.songlib.feature.listing.view.ListingScreen
import com.songlib.feature.listing.viewmodel.ListingViewModel

internal const val ADAPTIVE_ORIGIN_KEY = "adaptive_origin_route"

// Holds the current pane mode and its full-screen toggle.
internal class AdaptiveNavigationState(
    val isWideWindow: Boolean,
    private val expandedRoute: String?,
    private val onToggle: (String) -> Unit,
) {
    fun isSplit(route: String) = isWideWindow && expandedRoute != route

    fun isFullScreen(route: String) = isWideWindow && expandedRoute == route

    fun toggleFullScreen(route: String) = onToggle(route)
}

// Places the source list and selected content in a one-to-two pane layout.
@Composable
internal fun AdaptiveDetailPane(
    isSplit: Boolean,
    leftPane: @Composable () -> Unit,
    rightPane: @Composable () -> Unit,
) {
    if (!isSplit) {
        rightPane()
        return
    }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(0.4f).fillMaxHeight()) { leftPane() }
        VerticalDivider(Modifier.fillMaxHeight().padding(vertical = 8.dp))
        Box(Modifier.weight(0.6f).fillMaxHeight()) { rightPane() }
    }
}

// Remembers the list route that owns the current adaptive detail pane.
@Composable
internal fun rememberAdaptiveOrigin(
    navController: NavHostController,
    currentRoute: String,
): String {
    val currentEntry = navController.currentBackStackEntry
    val originRoute = remember(currentEntry) { resolveAdaptiveOrigin(navController, currentRoute) }
    SideEffect { currentEntry?.savedStateHandle?.set(ADAPTIVE_ORIGIN_KEY, originRoute) }
    return originRoute
}

// Resolves the current split view's source from its navigation history.
internal fun resolveAdaptiveOrigin(
    navController: NavHostController,
    currentRoute: String,
): String {
    val previousEntry = navController.previousBackStackEntry
    val previousRoute = previousEntry?.destination?.route
    val inheritedRoute = previousEntry?.savedStateHandle?.get<String>(ADAPTIVE_ORIGIN_KEY)
    return when (currentRoute) {
        Routes.PRESENT -> when (previousRoute) {
            Routes.LISTING -> Routes.LISTING
            Routes.PRESENT -> inheritedRoute ?: Routes.HOME
            else -> previousRoute ?: Routes.HOME
        }
        Routes.DRAFT_PRESENT -> if (previousRoute == Routes.DRAFT_PRESENT) {
            inheritedRoute ?: Routes.DRAFTS
        } else {
            previousRoute ?: Routes.DRAFTS
        }
        Routes.LISTING -> if (previousRoute == Routes.PRESENT) {
            inheritedRoute ?: Routes.HOME
        } else {
            previousRoute ?: Routes.HOME
        }
        else -> previousRoute ?: Routes.HOME
    }
}

// Reuses the existing source destination and its view model in the left pane.
@SuppressLint("UnrememberedGetBackStackEntry")
@Composable
internal fun AdaptiveListPane(
    navController: NavHostController,
    originRoute: String,
    prefsRepo: PrefsRepo,
    showHomeNavigationBar: Boolean = false,
) {
    when (originRoute) {
        Routes.DRAFTS -> {
            val draftsEntry = remember(navController) {
                navController.getBackStackEntry(Routes.DRAFTS)
            }
            val viewModel: DraftsViewModel = hiltViewModel(draftsEntry)
            DraftsScreen(navController, viewModel, isSidePane = true)
        }
        Routes.LISTING -> {
            val listingEntry = remember(navController) {
                navController.getBackStackEntry(Routes.LISTING)
            }
            val viewModel: ListingViewModel = hiltViewModel(listingEntry)
            val listing = remember(listingEntry) {
                listingEntry.savedStateHandle.get<ListingUi>("listing")
            }
            ListingScreen(
                navController = navController,
                viewModel = viewModel,
                listing = listing,
                prefsRepo = prefsRepo,
                isSidePane = true,
            )
        }
        else -> {
            val homeEntry = remember(navController) {
                navController.getBackStackEntry(Routes.HOME)
            }
            val viewModel: HomeViewModel = hiltViewModel(homeEntry)
            HomeScreen(
                navController = navController,
                homeViewModel = viewModel,
                prefsRepo = prefsRepo,
                showNavigationBar = showHomeNavigationBar,
                showOverflowMenu = false,
                isAdaptiveLayout = true,
            )
        }
    }
}
