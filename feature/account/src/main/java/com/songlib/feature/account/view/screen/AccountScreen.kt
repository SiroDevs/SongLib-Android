package com.songlib.feature.account.view.screen

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.songlib.core.common.entity.AuthState
import com.songlib.core.common.utils.Routes
import com.songlib.core.ui.R
import com.songlib.core.ui.components.action.AppTopBar
import com.songlib.feature.account.view.components.AccountHeader
import com.songlib.feature.account.view.components.ConfirmActionDialog
import com.songlib.feature.account.view.components.EmailSignInDialog
import com.songlib.feature.account.viewmodel.AccountViewModel
import com.songlib.feature.account.viewmodel.SignInStep

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun AccountScreen(
    navController: NavHostController,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val authState by viewModel.authState.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val signIn by viewModel.signIn.collectAsState()
    val context = LocalContext.current
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(authState) {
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

    if (signIn.step != SignInStep.Closed) {
        EmailSignInDialog(
            state = signIn,
            onSubmitEmail = viewModel::submitEmail,
            onSubmitCode = viewModel::submitCode,
            onResendCode = viewModel::resendCode,
            onChangeEmail = viewModel::changeEmail,
            onDismiss = viewModel::dismissSignIn,
        )
    }

    if (showSignOutConfirm) {
        ConfirmActionDialog(
            title = context.getString(R.string.account_sign_out_confirmation_title),
            message = context.getString(R.string.account_sign_out_confirmation_message),
            confirmLabel = context.getString(R.string.account_sign_out),
            onConfirm = {
                showSignOutConfirm = false
                viewModel.signOut()
                Toast.makeText(context, R.string.account_signed_out, Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSignOutConfirm = false },
        )
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = context.getString(R.string.account_delete_confirmation_title),
            message = context.getString(R.string.account_delete_confirmation_message),
            confirmLabel = context.getString(R.string.account_delete),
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
                title = context.getString(R.string.account_title),
                showGoBack = true,
                onNavIconClick = { navController.popBackStack() },
                actions = {
                    val isLoading = authState is AuthState.Loading
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else if (profile.isLoggedIn) {
                        IconButton(onClick = { showSignOutConfirm = true }) {
                            Icon(Icons.Default.Logout, contentDescription = context.getString(R.string.account_sign_out))
                        }
                    } else {
                        IconButton(onClick = viewModel::openSignIn) {
                            Icon(Icons.Default.Login, contentDescription = context.getString(R.string.account_sign_in))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            AccountHeader(profile = profile, onSignInClick = viewModel::openSignIn)
            HorizontalDivider()

            ListItem(
                leadingContent = { Icon(Icons.Default.History, contentDescription = context.getString(R.string.account_history_title)) },
                headlineContent = { Text(context.getString(R.string.account_history_title)) },
                modifier = Modifier.clickable { navController.navigate(Routes.HISTORY) }
            )
            HorizontalDivider()

            ListItem(
                leadingContent = { Icon(Icons.Default.EditNote, contentDescription = context.getString(R.string.account_drafts_title)) },
                headlineContent = { Text(context.getString(R.string.account_drafts_title)) },
                modifier = Modifier.clickable { navController.navigate(Routes.DRAFTS) }
            )
            HorizontalDivider()

            ListItem(
                leadingContent = { Icon(Icons.Default.Checklist, contentDescription = context.getString(R.string.account_edits_title)) },
                headlineContent = { Text(context.getString(R.string.account_edits_title)) },
                modifier = Modifier.clickable { navController.navigate(Routes.USER_EDITS) }
            )
            HorizontalDivider()

            if (profile.isAdmin) {
                ListItem(
                    leadingContent = {
                        Icon(
                            Icons.Default.AdminPanelSettings,
                            contentDescription = context.getString(R.string.account_admin_edits_title),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    headlineContent = {
                        Text(context.getString(R.string.account_admin_edits_title), color = MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier.clickable { navController.navigate(Routes.ADMIN_EDITS) }
                )
                HorizontalDivider()
            }

            if (profile.isLoggedIn) {
                ListItem(
                    leadingContent = {
                        Icon(
                            Icons.Default.DeleteForever,
                            contentDescription = context.getString(R.string.account_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    headlineContent = {
                        Text(context.getString(R.string.account_delete), color = MaterialTheme.colorScheme.error)
                    },
                    modifier = Modifier.clickable { showDeleteConfirm = true }
                )
                HorizontalDivider()
            }
        }
    }
}
