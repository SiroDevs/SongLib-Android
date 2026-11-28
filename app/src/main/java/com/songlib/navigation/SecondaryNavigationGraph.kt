package com.songlib.navigation

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.songlib.core.common.utils.Routes
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.data.repos.ThemeRepo
import com.songlib.core.database.model.DraftEntity
import com.songlib.core.database.model.SongEntity
import com.songlib.feature.account.view.screen.AccountScreen
import com.songlib.feature.account.viewmodel.AccountViewModel
import com.songlib.feature.casting.view.screen.CastingScreen
import com.songlib.feature.casting.viewmodel.CastingViewModel
import com.songlib.feature.donation.view.screens.DonationScreen
import com.songlib.feature.donation.view.screens.PaymentWebViewScreen
import com.songlib.feature.donation.viewmodel.DonationViewModel
import com.songlib.feature.edits.admin.view.screen.AdminEditsScreen
import com.songlib.feature.edits.admin.viewmodel.AdminEditsViewModel
import com.songlib.feature.edits.user.view.EditsScreen
import com.songlib.feature.edits.user.viewmodel.EditsViewModel
import com.songlib.feature.help.view.HelpScreen
import com.songlib.feature.history.view.screen.HistoryScreen
import com.songlib.feature.history.viewmodel.HistoryViewModel
import com.songlib.feature.how_it_works.view.HowItWorksScreen
import com.songlib.feature.selection.view.screen.SelectionScreen
import com.songlib.feature.selection.viewmodel.SelectionViewModel
import com.songlib.feature.settings.view.screen.SettingsScreen
import com.songlib.feature.settings.viewmodel.SettingsViewModel
import com.songlib.feature.song.editor.view.EditorScreen
import com.songlib.feature.song.editor.viewmodel.EditorViewModel
import com.songlib.viewmodel.MainViewModel
import kotlinx.coroutines.launch

// Adds selection, editing, account, settings, and support destinations.
internal fun NavGraphBuilder.secondaryNavigationGraph(
    navController: NavHostController,
    themeRepo: ThemeRepo,
    prefsRepo: PrefsRepo,
    mainViewModel: MainViewModel,
    onSignInRequest: (
        callback: (googleId: String, email: String, name: String, photo: String) -> Unit,
        onError: (message: String) -> Unit,
    ) -> Unit,
) {
    composable(
        route = Routes.SELECTION_ROUTE_PATTERN,
        arguments = listOf(
            navArgument(Routes.SELECTION_AUTO_ARG) {
                type = NavType.BoolType
                defaultValue = false
            },
        ),
    ) { entry ->
        val viewModel: SelectionViewModel = hiltViewModel()
        SelectionScreen(
            navController = navController,
            viewModel = viewModel,
            themeRepo = themeRepo,
            autoRecover = entry.arguments?.getBoolean(Routes.SELECTION_AUTO_ARG) == true,
        )
    }
    composable(Routes.EDITOR) {
        val song = navController.previousBackStackEntry
            ?.savedStateHandle?.get<SongEntity>("song_to_edit")
        val viewModel: EditorViewModel = hiltViewModel()
        if (song != null) EditorScreen(navController, song = song, viewModel = viewModel)
        else navController.popBackStack()
    }
    composable(Routes.DRAFT_EDITOR) {
        val draft = navController.previousBackStackEntry
            ?.savedStateHandle?.get<DraftEntity>("draft_to_edit")
        val viewModel: EditorViewModel = hiltViewModel()
        if (draft != null) EditorScreen(navController, draft = draft, viewModel = viewModel)
        else navController.popBackStack()
    }
    composable(Routes.SETTINGS) {
        val viewModel: SettingsViewModel = hiltViewModel()
        SettingsScreen(navController, viewModel, themeRepo) { mainViewModel.reset() }
    }
    composable(Routes.HOW_IT_WORKS) { HowItWorksScreen(navController) }
    composable(Routes.HELP) { HelpScreen(navController) }
    composable(Routes.DONATION) {
        val viewModel: DonationViewModel = hiltViewModel()
        DonationScreen(navController, viewModel)
    }
    composable(
        route = Routes.PAYMENT_WEBVIEW,
        arguments = listOf(navArgument("redirectUrl") { type = NavType.StringType }),
    ) { entry ->
        val redirectUrl = Routes.decodeRedirectUrl(
            entry.arguments?.getString("redirectUrl") ?: "",
        )
        val donationEntry = remember(entry) { navController.getBackStackEntry(Routes.DONATION) }
        val viewModel: DonationViewModel = hiltViewModel(donationEntry)
        val scope = rememberCoroutineScope()
        PaymentWebViewScreen(
            navController = navController,
            viewModel = viewModel,
            redirectUrl = redirectUrl,
            onPaymentComplete = { succeeded ->
                if (succeeded) {
                    scope.launch { prefsRepo.recordDonation() }
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = false }
                    }
                } else {
                    viewModel.resetState()
                    navController.popBackStack()
                }
            },
        )
    }
    composable(Routes.HISTORY) {
        val viewModel: HistoryViewModel = hiltViewModel()
        HistoryScreen(navController, viewModel)
    }
    composable(Routes.ACCOUNT) {
        val viewModel: AccountViewModel = hiltViewModel()
        AccountScreen(navController, viewModel, onSignInRequested = onSignInRequest)
    }
    composable(Routes.USER_EDITS) {
        val viewModel: EditsViewModel = hiltViewModel()
        EditsScreen(navController, prefsRepo, viewModel)
    }
    composable(Routes.ADMIN_EDITS) {
        val viewModel: AdminEditsViewModel = hiltViewModel()
        AdminEditsScreen(navController, viewModel)
    }
    composable(Routes.CASTING) {
        val viewModel: CastingViewModel = hiltViewModel()
        CastingScreen(navController, viewModel)
    }
}
