package com.songlib.feature.account.view.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.songlib.core.ui.R
import com.songlib.feature.account.viewmodel.SignInStep
import com.songlib.feature.account.viewmodel.SignInUiState

private const val CODE_LENGTH = 6

// Two-step email sign-in: enter the email, then the emailed code
@Composable
fun EmailSignInDialog(
    state: SignInUiState,
    onSubmitEmail: (String) -> Unit,
    onSubmitCode: (String) -> Unit,
    onResendCode: () -> Unit,
    onChangeEmail: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isCodeStep = state.step == SignInStep.Code
    var emailInput by rememberSaveable { mutableStateOf("") }
    var codeInput by rememberSaveable { mutableStateOf("") }
    val canSubmit = !state.isBusy && if (isCodeStep) codeInput.length == CODE_LENGTH else emailInput.isNotBlank()

    AlertDialog(
        onDismissRequest = { if (!state.isBusy) onDismiss() },
        title = {
            Text(stringResource(if (isCodeStep) R.string.account_code_title else R.string.account_sign_in_email_title))
        },
        text = {
            Column {
                if (isCodeStep) {
                    Text(stringResource(R.string.account_code_message, state.email))
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { value -> codeInput = value.filter(Char::isDigit).take(CODE_LENGTH) },
                        label = { Text(stringResource(R.string.account_code_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                    )
                    TextButton(
                        enabled = !state.isBusy,
                        onClick = { codeInput = ""; onResendCode() },
                    ) {
                        Text(stringResource(R.string.account_resend_code))
                    }
                    TextButton(
                        enabled = !state.isBusy,
                        onClick = { codeInput = ""; onChangeEmail() },
                    ) {
                        Text(stringResource(R.string.account_use_different_email))
                    }
                } else {
                    Text(stringResource(R.string.account_sign_in_email_message))
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text(stringResource(R.string.account_email_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                    )
                }
                state.errorMessage?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(message), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSubmit,
                onClick = { if (isCodeStep) onSubmitCode(codeInput) else onSubmitEmail(emailInput) },
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(if (isCodeStep) R.string.account_verify_code else R.string.account_send_code))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !state.isBusy, onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
