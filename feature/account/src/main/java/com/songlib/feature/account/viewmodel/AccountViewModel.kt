package com.songlib.feature.account.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.songlib.core.common.entity.AuthState
import com.songlib.core.common.utils.EmailValidator
import com.songlib.core.data.repos.DraftRepo
import com.songlib.core.data.repos.EditorRepo
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.data.repos.UserRepo
import com.songlib.core.network.auth.AuthFailure
import com.songlib.core.network.auth.AuthFailureReason
import com.songlib.core.ui.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserProfileState(
    val isLoggedIn: Boolean = false,
    val isAdmin: Boolean = false,
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val userRepo: UserRepo,
    private val prefsRepo: PrefsRepo,
    private val draftRepo: DraftRepo,
    private val editorRepo: EditorRepo,
) : ViewModel() {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _signIn = MutableStateFlow(SignInUiState())
    val signIn: StateFlow<SignInUiState> = _signIn.asStateFlow()

    private val _profile = MutableStateFlow(readProfileFromPrefs())
    val profile: StateFlow<UserProfileState> = _profile.asStateFlow()

    private fun readProfileFromPrefs() = UserProfileState(
        isLoggedIn = prefsRepo.isLoggedIn,
        isAdmin = prefsRepo.isAdmin,
        name = prefsRepo.loggedInName,
        email = prefsRepo.loggedInEmail,
        photoUrl = prefsRepo.loggedInPhotoUrl,
    )

    private fun refreshProfile() {
        _profile.value = readProfileFromPrefs()
    }

    private fun failureOf(error: Throwable) =
        (error as? AuthFailure)?.reason ?: AuthFailureReason.UNKNOWN

    fun openSignIn() {
        _signIn.value = SignInUiState(step = SignInStep.Email)
    }

    fun dismissSignIn() {
        _signIn.value = SignInUiState()
    }

    fun changeEmail() {
        _signIn.update { it.copy(step = SignInStep.Email, isBusy = false, errorMessage = null) }
    }

    fun submitEmail(email: String) {
        val normalizedEmail = email.trim()
        if (!EmailValidator.isValid(normalizedEmail)) {
            _signIn.update { it.copy(isBusy = false, errorMessage = R.string.auth_error_invalid_email) }
            return
        }

        viewModelScope.launch {
            _signIn.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                userRepo.requestSignInCode(normalizedEmail)
                _signIn.value = SignInUiState(step = SignInStep.Code, email = normalizedEmail)
            } catch (error: Exception) {
                _signIn.update { it.copy(isBusy = false, errorMessage = failureOf(error).toMessageRes()) }
            }
        }
    }

    fun resendCode() {
        submitEmail(_signIn.value.email)
    }

    fun submitCode(code: String) {
        viewModelScope.launch {
            _signIn.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                val userId = userRepo.verifySignInCode(_signIn.value.email, code)
                _signIn.value = SignInUiState()
                finishSignIn(userId)
            } catch (error: Exception) {
                _signIn.update { it.copy(isBusy = false, errorMessage = failureOf(error).toMessageRes()) }
            }
        }
    }

    private suspend fun finishSignIn(userId: Int) {
        _authState.value = AuthState.Loading
        runCatching {
            draftRepo.syncDraftsToRemote(userId)
            editorRepo.syncEditsToRemote(userId)
            editorRepo.syncEditStatuses(userId)
            userRepo.syncBookSelection(userId)
        }
        refreshProfile()
        _authState.value = AuthState.Success(userId)
    }

    fun signOut() {
        viewModelScope.launch {
            userRepo.signOut()
            refreshProfile()
            _authState.value = AuthState.Idle
        }
    }

    fun deleteAccount(onFinished: (isDeleted: Boolean) -> Unit) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val isDeleted = runCatching { userRepo.deleteAccount() }.isSuccess
            refreshProfile()
            _authState.value = AuthState.Idle
            onFinished(isDeleted)
        }
    }
}
