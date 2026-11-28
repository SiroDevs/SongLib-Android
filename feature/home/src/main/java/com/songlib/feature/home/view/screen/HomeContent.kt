package com.songlib.feature.home.view.screen

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.songlib.core.common.utils.Routes
import com.songlib.core.common.utils.lyricsString
import com.songlib.core.common.utils.songShareString
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.ui.components.general.QuickFormDialog
import com.songlib.feature.home.viewmodel.HomeViewModel
import com.songlib.core.ui.components.action.ChoosingListingSheet
import com.songlib.feature.home.view.components.actions.HomeAppBar
import com.songlib.feature.home.view.components.actions.HomeTab
import com.songlib.feature.home.view.components.promo.ChurchLibPromo
import com.songlib.feature.home.view.components.actions.homeTabs
import com.songlib.feature.home.view.screen.tabs.HomeLikes
import com.songlib.feature.home.view.screen.tabs.HomeListings
import com.songlib.feature.home.view.screen.tabs.HomeSearch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeContent(
    navController: NavHostController,
    viewModel: HomeViewModel,
    prefsRepo: PrefsRepo,
    showNavigationBar: Boolean = true,
    showOverflowMenu: Boolean = true,
    isAdaptiveLayout: Boolean = false,
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val pagerState = rememberPagerState(
        initialPage = homeTabs.indexOf(selectedTab).coerceAtLeast(0),
        pageCount = { homeTabs.size }
    )

    val selectedSongs by viewModel.selectedSongs.collectAsState()
    val selectedListings by viewModel.selectedListings.collectAsState()
    val listings by viewModel.listings.collectAsState(initial = emptyList())
    val filteredSongs by viewModel.filtered.collectAsState(initial = emptyList())
    val likedSongs by viewModel.likes.collectAsState(initial = emptyList())
    val books by viewModel.books.collectAsState(initial = emptyList())
    val demoMode by viewModel.demoMode.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.refreshDemoMode() }

    ChurchLibPromo(prefsRepo = prefsRepo, enabled = !demoMode)

    var showListingSheet by remember { mutableStateOf(false) }
    var showAddListingDialog by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        viewModel.setSelectedTab(homeTabs[pagerState.currentPage])
    }

    LaunchedEffect(selectedTab) {
        val idx = homeTabs.indexOf(selectedTab)
        if (idx >= 0 && pagerState.currentPage != idx) {
            pagerState.animateScrollToPage(idx)
        }
    }

    AdaptiveDefaultSongSelection(
        navController = navController,
        isAdaptiveLayout = isAdaptiveLayout,
        selectedTab = selectedTab,
        filteredSongs = filteredSongs,
        likedSongs = likedSongs,
        books = books,
    )

    if (showAddListingDialog) {
        QuickFormDialog(
            title = "New Listing",
            label = "Listing title",
            onDismiss = { showAddListingDialog = false },
            onConfirm = { title ->
                if (viewModel.checkAndHandleNewListing()) viewModel.saveListing(title)
                showAddListingDialog = false
            }
        )
    }

    if (showListingSheet) {
        ChoosingListingSheet(
            listings = listings,
            onDismiss = { showListingSheet = false },
            onNewListClick = {
                showListingSheet = false
                if (viewModel.checkAndHandleNewListing()) showAddListingDialog = true
            },
            onListingClick = { listing ->
                viewModel.saveListItems(listing, selectedSongs)
                showListingSheet = false
                viewModel.clearSongSelection()
            },
            onDone = { showListingSheet = false }
        )
    }

    val topBarTitle = when {
        selectedSongs.isNotEmpty() -> "${selectedSongs.size} selected"
        selectedListings.isNotEmpty() -> "${selectedListings.size} selected"
        selectedTab == HomeTab.Search -> "SongLib"
        selectedTab == HomeTab.Likes -> "Liked Songs"
        selectedTab == HomeTab.Listings -> "Song Listings"
        else -> "SongLib"
    }

    Scaffold(
        topBar = {
            HomeAppBar(
                title = topBarTitle,
                selectedTab = selectedTab,
                selectedSongs = selectedSongs,
                selectedListings = selectedListings,
                onClearSongSelection = viewModel::clearSongSelection,
                onClearListingSelection = viewModel::clearListingSelection,
                onLikeSongs = { viewModel.likeSongs(selectedSongs) },
                onShareSong = {
                    val song = selectedSongs.first()
                    val shareText = songShareString(song.title, lyricsString(song.content))
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share song via"))
                    viewModel.clearSongSelection()
                },
                onShowListingSheet = { showListingSheet = true },
                onDeleteListings = { viewModel.deleteListings(selectedListings) },
                onAddListing = { showAddListingDialog = true },
                navController = navController,
                prefsRepo = prefsRepo,
                showOverflowMenu = showOverflowMenu,
            )
        },
        bottomBar = {
            if (showNavigationBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.onPrimary) {
                    homeTabs.forEach { homeTab ->
                        NavigationBarItem(
                            icon = { Icon(homeTab.icon, contentDescription = homeTab.title) },
                            label = { Text(homeTab.title) },
                            selected = selectedTab == homeTab,
                            onClick = { viewModel.setSelectedTab(homeTab) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
                .padding(top = paddingValues.calculateTopPadding()),
            userScrollEnabled = true,
        ) { page ->
            when (homeTabs[page]) {
                HomeTab.Search -> HomeSearch(
                    viewModel = viewModel,
                    navController = navController,
                    prefsRepo = prefsRepo,
                    onShowDonation = { navController.navigate(Routes.DONATION) },
                )

                HomeTab.Likes -> HomeLikes(
                    viewModel = viewModel,
                    navController = navController,
                    prefsRepo = prefsRepo,
                    onShowDonation = { navController.navigate(Routes.DONATION) },
                )

                HomeTab.Listings -> HomeListings(
                    viewModel = viewModel,
                    navController = navController,
                    prefsRepo = prefsRepo,
                    onShowDonation = { navController.navigate(Routes.DONATION) },
                )
            }
        }
    }
}
