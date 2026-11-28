package com.songlib.feature.song.presentor.view.screen

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.songlib.core.database.model.ListingUi
import com.songlib.core.database.model.SongEntity
import com.songlib.core.ui.components.action.ChoosingListingSheet
import com.songlib.core.ui.components.general.QuickFormDialog
import com.songlib.feature.song.presentor.view.components.ReportSongDialog
import com.songlib.feature.song.presentor.view.components.SongShareSheet

// Renders the presenter's report, listing, and share overlays.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PresenterOverlays(
    showReportDialog: Boolean,
    onReportDialogDismiss: () -> Unit,
    isReportSubmitting: Boolean,
    songTitle: String,
    onSubmitReport: (String, String) -> Unit,
    showAddListingDialog: Boolean,
    onAddListingDismiss: () -> Unit,
    onAddListing: (String) -> Unit,
    showListingSheet: Boolean,
    listings: List<ListingUi>,
    onListingSheetDismiss: () -> Unit,
    onNewListing: () -> Unit,
    onListingClick: (ListingUi) -> Unit,
    onListingDone: () -> Unit,
    showShareSheet: Boolean,
    currentSong: SongEntity?,
    bookName: String?,
    lyrics: String,
    shareText: String,
    onShareDismiss: () -> Unit,
) {
    if (showReportDialog) {
        ReportSongDialog(
            songTitle = songTitle,
            isSubmitting = isReportSubmitting,
            onDismiss = onReportDialogDismiss,
            onSubmit = onSubmitReport,
        )
    }
    if (showAddListingDialog) {
        QuickFormDialog(
            onDismiss = onAddListingDismiss,
            onConfirm = onAddListing,
        )
    }
    if (showListingSheet) {
        ChoosingListingSheet(
            listings = listings,
            onDismiss = onListingSheetDismiss,
            onNewListClick = onNewListing,
            onListingClick = onListingClick,
            onDone = onListingDone,
        )
    }
    if (showShareSheet && currentSong != null) {
        SongShareSheet(
            songTitle = songTitle,
            bookName = bookName,
            lyrics = lyrics,
            shareText = shareText,
            onDismiss = onShareDismiss,
        )
    }
}
