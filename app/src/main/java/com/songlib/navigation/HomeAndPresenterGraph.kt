package com.songlib.navigation

import androidx.compose.runtime.SideEffect
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.songlib.core.common.utils.Routes
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.database.model.BookEntity
import com.songlib.core.database.model.DraftEntity
import com.songlib.core.database.model.ListingUi
import com.songlib.core.database.model.SongEntity
import com.songlib.feature.drafts.list.view.DraftsScreen
import com.songlib.feature.drafts.list.viewmodel.DraftsViewModel
import com.songlib.feature.drafts.present.view.DraftPresenterScreen
import com.songlib.feature.drafts.present.viewmodel.DraftPresenterViewModel
import com.songlib.feature.home.view.screen.HomeScreen
import com.songlib.feature.home.viewmodel.HomeViewModel
import com.songlib.feature.listing.view.ListingScreen
import com.songlib.feature.listing.viewmodel.ListingViewModel
import com.songlib.feature.song.presentor.view.screen.PresenterScreen
import com.songlib.feature.song.presentor.viewmodel.PresenterViewModel

// Adds the home, song, draft, and listing destinations.
internal fun NavGraphBuilder.homeAndPresenterGraph(
    navController: NavHostController,
    prefsRepo: PrefsRepo,
    adaptiveState: AdaptiveNavigationState,
) {
    composable(Routes.HOME) {
        val viewModel: HomeViewModel = hiltViewModel()
        HomeScreen(
            navController = navController,
            homeViewModel = viewModel,
            prefsRepo = prefsRepo,
            showNavigationBar = !adaptiveState.isWideWindow,
            showOverflowMenu = !adaptiveState.isWideWindow,
            isAdaptiveLayout = adaptiveState.isWideWindow,
        )
    }
    composable(Routes.PRESENT) {
        val book = navController.previousBackStackEntry
            ?.savedStateHandle?.get<BookEntity>("book")
        val song = navController.previousBackStackEntry
            ?.savedStateHandle?.get<SongEntity>("song")
        val viewModel: PresenterViewModel = hiltViewModel()
        val originRoute = rememberAdaptiveOrigin(navController, Routes.PRESENT)
        val isSplit = adaptiveState.isSplit(Routes.PRESENT)
        AdaptiveDetailPane(
            isSplit = isSplit,
            leftPane = { AdaptiveListPane(navController, originRoute, prefsRepo) },
            rightPane = {
                PresenterScreen(
                    navController = navController,
                    viewModel = viewModel,
                    book = book,
                    song = song,
                    isAdaptivePane = isSplit,
                    isFullScreen = adaptiveState.isFullScreen(Routes.PRESENT),
                    onToggleFullScreen = { adaptiveState.toggleFullScreen(Routes.PRESENT) },
                )
            },
        )
    }
    composable(Routes.DRAFTS) {
        val viewModel: DraftsViewModel = hiltViewModel()
        DraftsScreen(navController, viewModel)
    }
    composable(Routes.DRAFT_PRESENT) {
        val draft = navController.previousBackStackEntry
            ?.savedStateHandle?.get<DraftEntity>("draft")
        val viewModel: DraftPresenterViewModel = hiltViewModel()
        val originRoute = rememberAdaptiveOrigin(navController, Routes.DRAFT_PRESENT)
        val isSplit = adaptiveState.isSplit(Routes.DRAFT_PRESENT)
        if (draft != null) {
            AdaptiveDetailPane(
                isSplit = isSplit,
                leftPane = { AdaptiveListPane(navController, originRoute, prefsRepo) },
                rightPane = {
                    DraftPresenterScreen(
                        navController = navController,
                        draft = draft,
                        horizontalSlides = prefsRepo.horizontalSlides,
                        viewModel = viewModel,
                        isAdaptivePane = isSplit,
                        isFullScreen = adaptiveState.isFullScreen(Routes.DRAFT_PRESENT),
                        onToggleFullScreen = {
                            adaptiveState.toggleFullScreen(Routes.DRAFT_PRESENT)
                        },
                    )
                },
            )
        } else {
            navController.popBackStack()
        }
    }
    composable(Routes.LISTING) {
        val listing = navController.previousBackStackEntry
            ?.savedStateHandle?.get<ListingUi>("listing")
        val listingEntry = navController.currentBackStackEntry
        SideEffect { listingEntry?.savedStateHandle?.set("listing", listing) }
        val viewModel: ListingViewModel = hiltViewModel()
        val originRoute = rememberAdaptiveOrigin(navController, Routes.LISTING)
        val isSplit = adaptiveState.isSplit(Routes.LISTING)
        AdaptiveDetailPane(
            isSplit = isSplit,
            leftPane = { AdaptiveListPane(navController, originRoute, prefsRepo) },
            rightPane = {
                ListingScreen(
                    navController = navController,
                    viewModel = viewModel,
                    listing = listing,
                    prefsRepo = prefsRepo,
                    isAdaptivePane = isSplit,
                    isFullScreen = adaptiveState.isFullScreen(Routes.LISTING),
                    onToggleFullScreen = { adaptiveState.toggleFullScreen(Routes.LISTING) },
                )
            },
        )
    }
}
