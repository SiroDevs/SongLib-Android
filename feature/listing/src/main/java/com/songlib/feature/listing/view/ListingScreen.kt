package com.songlib.feature.listing.view

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.songlib.core.database.model.*
import com.songlib.core.common.entity.UiState
import com.songlib.core.common.utils.Routes
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.ui.components.action.AppTopBar
import com.songlib.core.ui.components.general.*
import com.songlib.core.ui.components.indicators.*
import com.songlib.feature.listing.viewmodel.ListingViewModel

private const val ADAPTIVE_DEFAULT_SONG_KEY = "adaptive_default_song_selected"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingScreen(
    navController: NavHostController,
    viewModel: ListingViewModel,
    listing: ListingUi?,
    prefsRepo: PrefsRepo,
    isAdaptivePane: Boolean = false,
    isFullScreen: Boolean = false,
    isSidePane: Boolean = false,
    onToggleFullScreen: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val listingTitle by viewModel.listingTitle.collectAsState()
    val listedSongs by viewModel.listedSongs.collectAsState(initial = emptyList())
    var selectedSongs by remember { mutableStateOf<Set<SongEntity>>(emptySet()) }
    var showEditAlert by rememberSaveable { mutableStateOf(false) }
    var showDeleteAlert by rememberSaveable { mutableStateOf(false) }

    if (showEditAlert) {
        QuickFormDialog(
            title = "Edit List Title",
            label = "Listing title",
            initialValue = listingTitle,
            onDismiss = { showEditAlert = false },
            onConfirm = { title ->
                viewModel.saveListing(title)
                showEditAlert = false
            }
        )
    }

    if (showDeleteAlert) {
        ConfirmDialog(
            title = "Delete this listing",
            message = "Are you sure you want to delete the listing: $listingTitle",
            onDismiss = { showDeleteAlert = false },
            onConfirm = {
                viewModel.deleteListing(listing?.id ?: 0)
                navController.popBackStack()
            }
        )
    }

    LaunchedEffect(listing) {
        listing?.let { viewModel.loadListing(it) }
    }

    LaunchedEffect(
        listing?.id,
        listedSongs.firstOrNull()?.songId,
        uiState,
        isAdaptivePane,
        isSidePane,
        isFullScreen,
    ) {
        if (!isAdaptivePane || isSidePane || isFullScreen) return@LaunchedEffect
        if (uiState != UiState.Loaded) return@LaunchedEffect
        val firstSong = listedSongs.firstOrNull() ?: return@LaunchedEffect
        val listingEntry = navController.currentBackStackEntry ?: return@LaunchedEffect
        if (listingEntry.savedStateHandle.get<Boolean>(ADAPTIVE_DEFAULT_SONG_KEY) == true) {
            return@LaunchedEffect
        }

        listingEntry.savedStateHandle[ADAPTIVE_DEFAULT_SONG_KEY] = true
        listingEntry.savedStateHandle.remove<BookEntity>("book")
        listingEntry.savedStateHandle["song"] = firstSong
        navController.navigate(Routes.PRESENT)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = listingTitle,
                showGoBack = !isSidePane,
                showCloseIcon = isAdaptivePane,
                isFullScreen = isFullScreen,
                onToggleFullScreen = onToggleFullScreen.takeIf {
                    !isSidePane && (isAdaptivePane || isFullScreen)
                },
                actions = {
                    IconButton(onClick = { showEditAlert = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "")
                    }
                    IconButton(onClick = { showDeleteAlert = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "")
                    }
                },
                onNavIconClick = { navController.popBackStack() },
            )
        }
    ) {
        Box(
            modifier = Modifier
                .padding(it)
                .fillMaxSize()
        ) {
            when (uiState) {
                is UiState.Error -> ErrorState(
                    message = (uiState as UiState.Error).message,
                    retryAction = { }
                )

                UiState.Loaded -> {
                    if (listedSongs.isEmpty()) {
                        EmptyState(
                            message = "Start adding songs to this song list,\\nif you don't want to see this again",
                            messageIcon = Icons.Default.FavoriteBorder
                        )
                    } else {
                        ListedSongs(
                            songs = listedSongs,
                            navController = navController,
                            selectedSongs = selectedSongs,
                            onSongSelected = { }
                        )
                    }
                }

                UiState.Loading -> {}

                else -> EmptyState()
            }
        }
    }
}
