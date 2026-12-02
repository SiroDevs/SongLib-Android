package com.songlib.feature.account.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.songlib.core.common.utils.EmailValidator
import com.songlib.core.ui.R
import com.songlib.feature.account.viewmodel.SignInStep
import com.songlib.feature.account.viewmodel.SignInUiState

internal const val CODE_LENGTH = 6

// Logged-out sheet body: email form first, then six code cells once the code is on its way
@Composable
fun SignInSheetContent(
    step: SignInStep,
    state: SignInUiState,
    onSubmitEmail: (String) -> Unit,
    onSubmitCode: (String) -> Unit,
    onResendCode: () -> Unit,
    onChangeEmail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (step == SignInStep.Code) {
            CodeStep(state, onSubmitCode, onResendCode, onChangeEmail)
        } else {
            EmailStep(state, onSubmitEmail)
        }
    }
}

@Composable
private fun EmailStep(
    state: SignInUiState,
    onSubmitEmail: (String) -> Unit,
) {
    var email by rememberSaveable { mutableStateOf(state.email) }
    val focusRequester = remember { FocusRequester() }
    val isEmailInvalid = email.isNotBlank() && !EmailValidator.isValid(email)
    val canSubmit = !state.isBusy && email.isNotBlank() && !isEmailInvalid

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Text(stringResource(R.string.account_sign_in_email_title), style = MaterialTheme.typography.titleLarge)
    Text(
        text = stringResource(R.string.account_sign_in_email_message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text(stringResource(R.string.account_email_label)) },
        singleLine = true,
        enabled = !state.isBusy,
        isError = isEmailInvalid || state.errorMessage != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (canSubmit) onSubmitEmail(email) }),
        supportingText = if (isEmailInvalid) {
            { Text(stringResource(R.string.auth_error_invalid_email)) }
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
    )

    ErrorText(state)

    PrimaryAction(
        label = stringResource(R.string.account_send_code),
        isBusy = state.isBusy,
        enabled = canSubmit,
        onClick = { onSubmitEmail(email) },
    )
}

@Composable
private fun CodeStep(
    state: SignInUiState,
    onSubmitCode: (String) -> Unit,
    onResendCode: () -> Unit,
    onChangeEmail: () -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Text(stringResource(R.string.account_code_title), style = MaterialTheme.typography.titleLarge)
    Text(
        text = stringResource(R.string.account_code_message, state.email),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(Modifier.height(4.dp))

    OtpCodeField(
        value = code,
        onValueChange = { value ->
            code = value
            // Submit as soon as the last cell is filled
            if (value.length == CODE_LENGTH && !state.isBusy) onSubmitCode(value)
        },
        enabled = !state.isBusy,
        isError = state.errorMessage != null,
        focusRequester = focusRequester,
    )

    ErrorText(state)

    PrimaryAction(
        label = stringResource(R.string.account_verify_code),
        isBusy = state.isBusy,
        enabled = !state.isBusy && code.length == CODE_LENGTH,
        onClick = { onSubmitCode(code) },
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(enabled = !state.isBusy, onClick = { code = ""; onResendCode() }) {
            Text(stringResource(R.string.account_resend_code))
        }
        TextButton(enabled = !state.isBusy, onClick = { code = ""; onChangeEmail() }) {
            Text(stringResource(R.string.account_use_different_email))
        }
    }
}

@Composable
private fun ErrorText(state: SignInUiState) {
    state.errorMessage?.let { message ->
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun PrimaryAction(
    label: String,
    isBusy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(label)
        }
    }
}
