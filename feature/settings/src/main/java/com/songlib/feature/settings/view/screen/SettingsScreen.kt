package com.songlib.feature.settings.view.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.songlib.core.common.utils.Routes
import com.songlib.core.data.repos.ThemeRepo
import com.songlib.core.data.repos.appThemeName
import com.songlib.core.design_system.theme.ThemeSelectorDialog
import com.songlib.core.ui.components.action.AppTopBar
import com.songlib.feature.settings.viewmodel.SettingsViewModel
import com.songlib.feature.settings.view.components.AlsoBySiroDevs
import com.songlib.feature.settings.view.components.ConfirmResetDialog
import com.songlib.feature.settings.view.components.LegalPolicySection
import com.songlib.feature.settings.view.components.SettingsSectionTitle

@Composable
fun SettingsScreen(
    navController: NavHostController,
    settViewModel: SettingsViewModel,
    themeRepo: ThemeRepo,
    showPrivacyPolicy: Boolean,
    onReset: () -> Unit,
) {
    val theme = themeRepo.selectedTheme
    var showMoreMenu by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        ConfirmResetDialog(
            onDismiss = { showResetDialog = false },
            onConfirm = {
                showResetDialog = false
                settViewModel.clearData { success ->
                    if (success) {
                        onReset()
                    }
                }
            }
        )
    }

    if (showThemeDialog) {
        ThemeSelectorDialog(
            current = theme,
            onDismiss = { showThemeDialog = false },
            onThemeSelected = {
                themeRepo.setTheme(it)
                showThemeDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "App Settings",
                showGoBack = true,
                onNavIconClick = { navController.popBackStack() },
                actions = {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More")
                    }

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Select Afresh") },
                            leadingIcon = { Icon(Icons.Default.DeleteForever, null) },
                            onClick = {
                                showMoreMenu = false
                                showResetDialog = true
                            }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            SettingsSectionTitle("Display")
            ListItem(
                leadingContent = { Icon(Icons.Default.Brightness6, "Theme") },
                headlineContent = { Text("App Theme") },
                supportingContent = { Text(appThemeName(theme)) },
                modifier = Modifier.clickable { showThemeDialog = true }
            )
            HorizontalDivider()

            SettingsSectionTitle("Song Presentation")
            ListItem(
                leadingContent = { Icon(Icons.Default.Swipe, "slides") },
                headlineContent = { Text("Song Slides") },
                supportingContent = { Text("Swipe verses horizontally") },
                trailingContent = {
                    Switch(
                        checked = settViewModel.horizontalSlides,
                        onCheckedChange = { settViewModel.updateHorizontalSlides(it) }
                    )
                }
            )
//            ListItem(
//                leadingContent = { Icon(Icons.Default.PlayArrow, "Auto Play") },
//                headlineContent = { Text("Auto Play") },
//                supportingContent = { Text("Automatically move through verses and chorus") },
//                trailingContent = {
//                    Switch(
//                        checked = settViewModel.autoPlayEnabled,
//                        onCheckedChange = { settViewModel.updateAutoPlayEnabled(it) }
//                    )
//                }
//            )
            HorizontalDivider()

            SettingsSectionTitle("Donate to SongLib")
            ListItem(
                leadingContent = {
                    Icon(
                        Icons.Default.VolunteerActivism,
                        contentDescription = null
                    )
                },
                headlineContent = { Text("Donate Now") },
                supportingContent = { Text("We need your support to continue serving you") },
                modifier = Modifier.clickable { navController.navigate(Routes.DONATION) },
            )
            HorizontalDivider()

            SettingsSectionTitle("SongBook Selection")
            ListItem(
                leadingContent = { Icon(Icons.Default.EditNote, "Reset") },
                headlineContent = { Text("Modify Collection") },
                supportingContent = { Text("Add or Remove Songbooks") },
                modifier = Modifier.clickable {
                    settViewModel.updateSelection(true)
                    navController.navigate(Routes.SELECTION) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
            ListItem(
                leadingContent = { Icon(Icons.Default.Refresh, "Reset") },
                headlineContent = { Text("Select Afresh") },
                supportingContent = { Text("Reset everything and start over") },
                modifier = Modifier.clickable { showResetDialog = true }
            )
            HorizontalDivider()

            SettingsSectionTitle("Demo Activation")
            ListItem(
                leadingContent = { Icon(Icons.Default.PlayCircleOutline, "Demo Mode") },
                headlineContent = { Text("Demo Mode") },
                supportingContent = { Text("Show guided tour on home screen") },
                trailingContent = {
                    Switch(
                        checked = settViewModel.demoMode,
                        onCheckedChange = { settViewModel.updateDemoMode(it) }
                    )
                }
            )
            HorizontalDivider()

            if (showPrivacyPolicy) LegalPolicySection()
            AlsoBySiroDevs()
        }
    }
}
