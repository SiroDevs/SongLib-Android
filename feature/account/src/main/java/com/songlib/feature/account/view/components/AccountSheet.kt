package com.songlib.feature.account.view.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.songlib.feature.account.viewmodel.SignInStep
import com.songlib.feature.account.viewmodel.SignInUiState
import com.songlib.feature.account.viewmodel.UserProfileState

// Bottom sheet opened from the account header.
// Logged out -> email / code sign-in. Logged in -> sign out + delete account.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    profile: UserProfileState,
    signIn: SignInUiState,
    // Last real sign-in step, so the sheet doesn't flash the email form while it closes after success
    shownStep: SignInStep,
    onSubmitEmail: (String) -> Unit,
    onSubmitCode: (String) -> Unit,
    onResendCode: () -> Unit,
    onChangeEmail: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Don't let a swipe close the sheet while a request is in flight
    val isBusy by rememberUpdatedState(signIn.isBusy)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target -> !(isBusy && target == SheetValue.Hidden) },
    )

    ModalBottomSheet(
        onDismissRequest = { if (!isBusy) onDismiss() },
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .imePadding(),
        ) {
            if (profile.isLoggedIn) {
                SignedInSheetContent(onSignOut = onSignOut, onDeleteAccount = onDeleteAccount)
            } else {
                SignInSheetContent(
                    step = shownStep,
                    state = signIn,
                    onSubmitEmail = onSubmitEmail,
                    onSubmitCode = onSubmitCode,
                    onResendCode = onResendCode,
                    onChangeEmail = onChangeEmail,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
