package com.songlib.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.songlib.R
import com.songlib.core.common.utils.Routes
import com.songlib.feature.home.view.components.actions.HomeTab
import com.songlib.feature.home.view.screen.resetAdaptiveDefaultSongSelection
import com.songlib.feature.home.viewmodel.HomeViewModel

internal val NAVIGATION_RAIL_WIDTH = 80.dp

// Centers SongLib's top-level destinations in the wide-screen navigation rail.
@Composable
internal fun PrimaryNavigationRail(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    currentRoute: String,
    originRoute: String,
    homeViewModel: HomeViewModel,
) {
    val selectedTab by homeViewModel.selectedTab.collectAsState()
    val destinations = listOf(
        RailDestination(Routes.HOME, HomeTab.Search, Icons.Default.Search, R.string.navigation_search),
        RailDestination(
            Routes.HOME,
            HomeTab.Likes,
            Icons.Default.FavoriteBorder,
            R.string.navigation_likes,
        ),
        RailDestination(
            Routes.HOME,
            HomeTab.Listings,
            Icons.Default.FormatListNumbered,
            R.string.navigation_listings,
        ),
        RailDestination(Routes.DRAFTS, null, Icons.Default.EditNote, R.string.navigation_drafts),
        RailDestination(Routes.HISTORY, null, Icons.Default.History, R.string.navigation_history),
        RailDestination(Routes.SETTINGS, null, Icons.Default.Settings, R.string.navigation_settings),
    )
    NavigationRail(modifier = modifier.width(NAVIGATION_RAIL_WIDTH).fillMaxHeight()) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
        ) {
            destinations.forEach { destination ->
                val selected = destination.isSelected(currentRoute, originRoute, selectedTab)
                NavigationRailItem(
                    selected = selected,
                    onClick = {
                        if (destination.homeTab != null) {
                            if (destination.homeTab != selectedTab ||
                                !isHomePaneVisible(currentRoute, originRoute)
                            ) {
                                resetAdaptiveDefaultSongSelection(navController)
                            }
                            homeViewModel.setSelectedTab(destination.homeTab)
                            if (!isHomePaneVisible(currentRoute, originRoute)) {
                                navigateToTopLevel(navController, Routes.HOME)
                            }
                        } else if (!isDestinationVisible(destination.route, currentRoute, originRoute)) {
                            navigateToTopLevel(navController, destination.route)
                        }
                    },
                    icon = { Icon(destination.icon, contentDescription = null) },
                    label = { Text(stringResource(destination.label)) },
                    alwaysShowLabel = true,
                )
            }
        }
    }
}

private fun isHomePaneVisible(currentRoute: String, originRoute: String): Boolean =
    currentRoute == Routes.HOME ||
        (currentRoute in setOf(Routes.PRESENT, Routes.LISTING) && originRoute == Routes.HOME)

private fun isDestinationVisible(
    targetRoute: String,
    currentRoute: String,
    originRoute: String,
): Boolean = currentRoute == targetRoute ||
    (targetRoute == Routes.DRAFTS && currentRoute == Routes.DRAFT_PRESENT && originRoute == Routes.DRAFTS)

private fun navigateToTopLevel(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private data class RailDestination(
    val route: String,
    val homeTab: HomeTab?,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: Int,
) {
    fun isSelected(currentRoute: String, originRoute: String, selectedTab: HomeTab): Boolean =
        when {
            homeTab == HomeTab.Listings && currentRoute in setOf(Routes.PRESENT, Routes.LISTING) &&
                originRoute == Routes.LISTING -> true
            homeTab != null -> isHomePaneVisible(currentRoute, originRoute) && selectedTab == homeTab
            route == Routes.DRAFTS -> currentRoute == Routes.DRAFTS ||
                (currentRoute == Routes.DRAFT_PRESENT && originRoute == Routes.DRAFTS)
            else -> route == currentRoute
        }
}
