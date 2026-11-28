package com.songlib.feature.song.presentor.view.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import com.songlib.core.database.model.SongEntity
import com.songlib.core.ui.R
import com.songlib.core.ui.components.action.AppTopBar
import com.songlib.feature.song.presentor.view.components.LikeSongBtn
import com.songlib.feature.song.presentor.view.components.PresentorMoreMenu

// Builds the presenter app bar and its song actions.
@Composable
internal fun PresenterToolbar(
    navController: NavHostController,
    title: String,
    bookTitle: String?,
    currentSong: SongEntity?,
    isLiked: Boolean,
    showMoreMenu: Boolean,
    isAdaptivePane: Boolean,
    isFullScreen: Boolean,
    onToggleFullScreen: () -> Unit,
    onLikeToggle: (SongEntity) -> Unit,
    onMoreMenuChange: (Boolean) -> Unit,
    onAddToList: () -> Unit,
    onReportSong: () -> Unit,
    onEditSong: () -> Unit,
    onCopyToDrafts: () -> Unit,
) {
    AppTopBar(
        title = title,
        tagline = bookTitle,
        showGoBack = true,
        showCloseIcon = isAdaptivePane,
        isFullScreen = isFullScreen,
        onToggleFullScreen = onToggleFullScreen.takeIf { isAdaptivePane || isFullScreen },
        onNavIconClick = { navController.popBackStack() },
        actions = {
            LikeSongBtn(isLiked, currentSong, onLikeToggle)
            IconButton(onClick = { onMoreMenuChange(true) }) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more))
            }
            PresentorMoreMenu(
                expanded = showMoreMenu,
                onDismiss = { onMoreMenuChange(false) },
                onAddToList = onAddToList,
                onReportSong = onReportSong,
                onEditSong = onEditSong,
                onCopyToDrafts = onCopyToDrafts,
            )
        },
    )
}
