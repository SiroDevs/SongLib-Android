package com.songlib.feature.song.presentor.view.screen

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.songlib.core.common.entity.UiState
import com.songlib.core.common.utils.AppFonts
import com.songlib.core.common.utils.Routes
import com.songlib.core.common.utils.songShareString
import com.songlib.core.database.model.BookEntity
import com.songlib.core.database.model.SongEntity
import com.songlib.core.ui.components.indicators.EmptyState
import com.songlib.core.ui.components.indicators.ErrorState
import com.songlib.core.ui.components.share.ScreenshotReminderDialog
import com.songlib.feature.song.presentor.viewmodel.PresenterViewModel
import com.songlib.feature.song.presentor.utils.ReportUiState
import com.songlib.feature.song.presentor.view.components.DemoOverlay
import com.songlib.feature.song.presentor.view.components.PresentorFab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresenterScreen(
    navController: NavHostController,
    viewModel: PresenterViewModel,
    song: SongEntity?,
    book: BookEntity?,
    isAdaptivePane: Boolean = false,
    isFullScreen: Boolean = false,
    onToggleFullScreen: () -> Unit = {},
) {
    val horizontalSlides = viewModel.horizontalSlides
    val autoPlayFeatureEnabled = viewModel.autoPlayFeatureEnabled
    val uiState by viewModel.uiState.collectAsState()
    val isLiked by viewModel.isLiked.collectAsState()
    val hasPreviousSong by viewModel.hasPreviousSong.collectAsState()
    val hasNextSong by viewModel.hasNextSong.collectAsState()
    val title by viewModel.title.collectAsState()
    val content by viewModel.content.collectAsState()
    val verses by viewModel.verses.collectAsState()
    val indicators by viewModel.indicators.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val listings by viewModel.listings.collectAsState()
    val fontSize by viewModel.fontSize.collectAsState()
    val reportState by viewModel.reportState.collectAsState()
    val isAutoPlaying by viewModel.isAutoPlaying.collectAsState()
    val autoPlayProgress by viewModel.autoPlayProgress.collectAsState()
    val context = LocalContext.current

    var showMoreMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showListingSheet by remember { mutableStateOf(false) }
    var showAddListingDialog by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showPresenterDemo by rememberSaveable { mutableStateOf(viewModel.demoMode) }

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(song) {
        song?.let { viewModel.loadSong(it, book?.title) }
    }
    LaunchedEffect(reportState) {
        if (reportState is ReportUiState.Success) {
            showReportDialog = false
            viewModel.resetReportState()
        }
    }
    if (uiState == UiState.Loaded) {
        ScreenshotReminderDialog(onShareClick = { showShareSheet = true })
    }

    PresenterOverlays(
        showReportDialog = showReportDialog,
        onReportDialogDismiss = {
            showReportDialog = false
            viewModel.resetReportState()
        },
        isReportSubmitting = reportState is ReportUiState.Submitting,
        songTitle = title,
        onSubmitReport = { type, description ->
            (currentSong ?: song)?.let { reportedSong ->
                viewModel.submitReport(
                    song = reportedSong,
                    bookId = book?.bookId ?: reportedSong.book,
                    reportType = type,
                    description = description,
                )
            }
        },
        showAddListingDialog = showAddListingDialog,
        onAddListingDismiss = { showAddListingDialog = false },
        onAddListing = { newTitle ->
            viewModel.saveListing(newTitle)
            showAddListingDialog = false
        },
        showListingSheet = showListingSheet,
        listings = listings,
        onListingSheetDismiss = { showListingSheet = false },
        onNewListing = {
            showListingSheet = false
            showAddListingDialog = true
        },
        onListingClick = { listing ->
            viewModel.saveListItem(listing, currentSong?.songId ?: song?.songId ?: 0)
            showListingSheet = false
        },
        onListingDone = { showListingSheet = false },
        showShareSheet = showShareSheet,
        currentSong = currentSong,
        bookName = book?.title,
        lyrics = content,
        shareText = songShareString(title, content),
        onShareDismiss = { showShareSheet = false },
    )

    Scaffold(
        topBar = {
            PresenterToolbar(
                navController = navController,
                title = title,
                bookTitle = book?.title,
                currentSong = currentSong,
                isLiked = isLiked,
                showMoreMenu = showMoreMenu,
                isAdaptivePane = isAdaptivePane,
                isFullScreen = isFullScreen,
                onToggleFullScreen = onToggleFullScreen,
                onLikeToggle = viewModel::likeSong,
                onMoreMenuChange = { showMoreMenu = it },
                onAddToList = {
                    if (viewModel.checkAndHandleNewListing()) showListingSheet = true
                    else showAddListingDialog = true
                },
                onReportSong = { showReportDialog = true },
                onEditSong = {
                    (currentSong ?: song)?.let { songToEdit ->
                        navController.currentBackStackEntry?.savedStateHandle
                            ?.set("song_to_edit", songToEdit)
                        navController.navigate(Routes.EDITOR)
                    }
                },
                onCopyToDrafts = {
                    (currentSong ?: song)?.let { viewModel.copyToDrafts(it) }
                },
            )
        },
        floatingActionButton = {
            PresentorFab(
                fontSize = fontSize,
                currentSong = currentSong,
                onResetFontSize = { viewModel.updateFontSize(AppFonts.DEFAULT_FONT_SP) },
                onShare = { shareText ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share song via"))
                },
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when (uiState) {
                is UiState.Error -> ErrorState(
                    message = (uiState as UiState.Error).message,
                    retryAction = {}
                )
                UiState.Loaded -> PresenterContent(
                    verses = verses,
                    indicators = indicators,
                    songTitle = title,
                    bookName = book?.title,
                    horizontalSlides = horizontalSlides,
                    hasPrevious = hasPreviousSong,
                    hasNext = hasNextSong,
                    fontSize = fontSize,
                    onFontSizeChange = { viewModel.updateFontSize(it) },
                    onNavigatePrevious = { viewModel.navigateToPrevious() },
                    onNavigateNext = { viewModel.navigateToNext() },
                    onVerseIndexChanged = { viewModel.onVerseIndexChanged(it) },
                    autoAdvanceTo = viewModel.autoAdvanceTo,
                    isAutoPlaying = isAutoPlaying,
                    autoPlayFeatureEnabled = autoPlayFeatureEnabled,
                    autoPlayIsMonitoring = autoPlayProgress.isMonitoring,
                    autoPlayElapsedSeconds = autoPlayProgress.elapsedSeconds,
                    autoPlayTotalSeconds = autoPlayProgress.totalSeconds,
                    onToggleAutoPlay = { viewModel.toggleAutoPlay() },
                )
                UiState.Loading -> { }
                else -> EmptyState()
            }
            DemoOverlay(
                isVisible = showPresenterDemo,
                onDismiss = { showPresenterDemo = false }
            )
        }
    }
}
