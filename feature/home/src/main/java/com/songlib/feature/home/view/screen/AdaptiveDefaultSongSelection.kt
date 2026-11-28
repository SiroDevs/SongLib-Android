package com.songlib.feature.home.view.screen

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import com.songlib.core.common.utils.Routes
import com.songlib.core.database.model.BookEntity
import com.songlib.core.database.model.SongEntity
import com.songlib.feature.home.view.components.actions.HomeTab

private const val ADAPTIVE_DEFAULT_TAB_KEY = "adaptive_default_song_tab"

// Clears the tab marker before a user re-enters a home destination.
fun resetAdaptiveDefaultSongSelection(navController: NavHostController) {
    navController.getBackStackEntry(Routes.HOME)
        .savedStateHandle.remove<String>(ADAPTIVE_DEFAULT_TAB_KEY)
}

// Opens the first Search or Likes song in the adaptive presenter when that tab is entered.
@SuppressLint("UnrememberedGetBackStackEntry")
@Composable
internal fun AdaptiveDefaultSongSelection(
    navController: NavHostController,
    isAdaptiveLayout: Boolean,
    selectedTab: HomeTab,
    filteredSongs: List<SongEntity>,
    likedSongs: List<SongEntity>,
    books: List<BookEntity>,
) {
    val firstSong = when (selectedTab) {
        HomeTab.Search -> filteredSongs.firstOrNull()
        HomeTab.Likes -> likedSongs.firstOrNull()
        else -> null
    }

    LaunchedEffect(isAdaptiveLayout, selectedTab, firstSong?.songId) {
        if (!isAdaptiveLayout || firstSong == null) return@LaunchedEffect
        val tabKey = when (selectedTab) {
            HomeTab.Search -> "search"
            HomeTab.Likes -> "likes"
            else -> return@LaunchedEffect
        }
        val homeEntry = navController.getBackStackEntry(Routes.HOME)
        if (homeEntry.savedStateHandle.get<String>(ADAPTIVE_DEFAULT_TAB_KEY) == tabKey) {
            return@LaunchedEffect
        }

        homeEntry.savedStateHandle[ADAPTIVE_DEFAULT_TAB_KEY] = tabKey
        homeEntry.savedStateHandle["song"] = firstSong
        val book = books.firstOrNull { it.bookId == firstSong.book }
        if (book == null) homeEntry.savedStateHandle.remove<BookEntity>("book")
        else homeEntry.savedStateHandle["book"] = book

        navController.navigate(Routes.PRESENT) {
            popUpTo(Routes.HOME)
            launchSingleTop = true
        }
    }
}
