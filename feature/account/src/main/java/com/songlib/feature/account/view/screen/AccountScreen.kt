package com.songlib.feature.account.view.screen

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.songlib.core.common.entity.AuthState
import com.songlib.core.common.utils.Routes
import com.songlib.core.ui.R
import com.songlib.core.ui.components.action.AppTopBar
import com.songlib.feature.account.R as AccountR
import com.songlib.feature.account.view.components.AccountHeader
import com.songlib.feature.account.view.components.AccountSheet
import com.songlib.feature.account.view.components.ConfirmActionDialog
import com.songlib.feature.account.viewmodel.AccountViewModel
import com.songlib.feature.account.viewmodel.SignInStep

@Composable
fun AccountScreen(
    navController: NavHostController,
    viewModel: AccountViewModel = hiltViewModel(),
    onEditClick: () -> Unit = {}, // TODO: assign the edit action
) {
    val authState by viewModel.authState.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val signIn by viewModel.signIn.collectAsState()
    val context = LocalContext.current

    var showSheet by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var shownStep by remember { mutableStateOf(SignInStep.Email) }

    // The VM resets sign-in state to Closed on success; hold on to the last real step for the sheet
    LaunchedEffect(signIn.step) {
        if (signIn.step != SignInStep.Closed) shownStep = signIn.step
    }

    LaunchedEffect(authState) {
        // Code verified (Loading) or sign-in finished (Success): the sheet's job is done
        if (authState is AuthState.Loading || authState is AuthState.Success) showSheet = false

        if (authState is AuthState.Success) {
            val welcome = if (profile.name.isBlank()) {
                context.getString(R.string.account_welcome_generic)
            } else {
                context.getString(R.string.account_welcome, profile.name)
            }
            Toast.makeText(context, welcome, Toast.LENGTH_SHORT).show()
        }
        if (authState is AuthState.Error) {
            Toast.makeText(context, (authState as AuthState.Error).message, Toast.LENGTH_SHORT).show()
        }
    }

    fun openSheet() {
        if (!profile.isLoggedIn) {
            shownStep = SignInStep.Email
            viewModel.openSignIn()
        }
        showSheet = true
    }

    fun closeSheet() {
        showSheet = false
        if (!profile.isLoggedIn) viewModel.dismissSignIn()
    }

    if (showSheet) {
        AccountSheet(
            profile = profile,
            signIn = signIn,
            shownStep = shownStep,
            onSubmitEmail = viewModel::submitEmail,
            onSubmitCode = viewModel::submitCode,
            onResendCode = viewModel::resendCode,
            onChangeEmail = viewModel::changeEmail,
            onSignOut = {
                showSheet = false
                viewModel.signOut()
                Toast.makeText(context, R.string.account_signed_out, Toast.LENGTH_SHORT).show()
            },
            onDeleteAccount = {
                showSheet = false
                showDeleteConfirm = true
            },
            onDismiss = ::closeSheet,
        )
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = stringResource(R.string.account_delete_confirmation_title),
            message = stringResource(R.string.account_delete_confirmation_message),
            confirmLabel = stringResource(R.string.account_delete),
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteAccount { isDeleted ->
                    val message = if (isDeleted) R.string.account_deleted else R.string.account_delete_failed
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "",
                showGoBack = true,
                onNavIconClick = { navController.popBackStack() },
                actions = {
                    IconButton(onClick = onEditClick) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(AccountR.string.account_edit))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (authState is AuthState.Loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                Spacer(Modifier.height(4.dp))
            }

            AccountHeader(profile = profile, onClick = ::openSheet)

            Spacer(Modifier.height(24.dp))

            AccountMenuItem(
                icon = Icons.Default.History,
                title = stringResource(R.string.account_history_title),
                subtitle = stringResource(AccountR.string.account_history_subtitle),
                onClick = { navController.navigate(Routes.HISTORY) },
            )
            AccountMenuItem(
                icon = Icons.Default.EditNote,
                title = stringResource(R.string.account_drafts_title),
                subtitle = stringResource(AccountR.string.account_drafts_subtitle),
                onClick = { navController.navigate(Routes.DRAFTS) },
            )
            AccountMenuItem(
                icon = Icons.Default.Checklist,
                title = stringResource(R.string.account_edits_title),
                subtitle = stringResource(AccountR.string.account_edits_subtitle),
                onClick = { navController.navigate(Routes.USER_EDITS) },
            )
            if (profile.isAdmin) {
                AccountMenuItem(
                    icon = Icons.Default.AdminPanelSettings,
                    title = stringResource(R.string.account_admin_edits_title),
                    subtitle = stringResource(AccountR.string.account_admin_edits_subtitle),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { navController.navigate(Routes.ADMIN_EDITS) },
                )
            }
        }
    }
}

// Icon + title + muted subtitle row, like the settings list in the reference
@Composable
private fun AccountMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = Color.Unspecified,
) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null, tint = tint.takeOrElse { MaterialTheme.colorScheme.onSurfaceVariant }) },
        headlineContent = { Text(title, color = tint.takeOrElse { MaterialTheme.colorScheme.onSurface }) },
        supportingContent = { Text(subtitle) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun Color.takeOrElse(block: @Composable () -> Color): Color = if (this == Color.Unspecified) block() else this
