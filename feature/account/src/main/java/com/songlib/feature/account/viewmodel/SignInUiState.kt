package com.songlib.feature.account.viewmodel

import androidx.annotation.StringRes
import com.songlib.core.network.auth.AuthFailureReason
import com.songlib.core.ui.R

enum class SignInStep { Closed, Email, Code }

data class SignInUiState(
    val step: SignInStep = SignInStep.Closed,
    val email: String = "",
    val isBusy: Boolean = false,
    @StringRes val errorMessage: Int? = null,
)

// Maps a sign-in failure to its localised message
@StringRes
fun AuthFailureReason.toMessageRes(): Int = when (this) {
    AuthFailureReason.INVALID_EMAIL -> R.string.auth_error_invalid_email
    AuthFailureReason.INVALID_CODE -> R.string.auth_error_invalid_code
    AuthFailureReason.TOO_MANY_ATTEMPTS -> R.string.auth_error_too_many_attempts
    AuthFailureReason.RATE_LIMITED -> R.string.auth_error_rate_limited
    AuthFailureReason.SEND_FAILED -> R.string.auth_error_send_failed
    AuthFailureReason.NETWORK -> R.string.auth_error_network
    AuthFailureReason.UNKNOWN -> R.string.sign_in_failed
}
