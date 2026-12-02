package com.songlib.core.data.repos

import android.util.Log
import com.songlib.core.network.auth.AuthFailure
import com.songlib.core.network.auth.AuthFailureReason
import com.songlib.core.network.auth.AuthTokenStore
import com.songlib.core.network.auth.toAuthFailure
import com.songlib.core.network.dtos.RefreshBody
import com.songlib.core.network.dtos.RequestCodeBody
import com.songlib.core.network.dtos.UserDto
import com.songlib.core.network.dtos.VerifyCodeBody
import com.songlib.core.network.services.AuthService
import com.songlib.core.network.services.SongLibService
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepo @Inject constructor(
    private val service: SongLibService,
    private val authService: AuthService,
    private val prefsRepo: PrefsRepo,
    private val tokenStore: AuthTokenStore,
) {
    // Emails a one-time sign-in code to the address
    suspend fun requestSignInCode(email: String) {
        try {
            authService.requestCode(RequestCodeBody(email.trim()))
        } catch (error: Exception) {
            throw error.toAuthFailure()
        }
    }

    // Exchanges the emailed code for a session and returns the user id
    suspend fun verifySignInCode(email: String, code: String): Int {
        val response = try {
            authService.verifyCode(VerifyCodeBody(email.trim(), code.trim()))
        } catch (error: Exception) {
            throw error.toAuthFailure()
        }
        val user = response.user ?: throw AuthFailure(AuthFailureReason.UNKNOWN)

        tokenStore.save(response.accessToken, response.refreshToken)
        saveProfile(user)
        return user.userId
    }

    private fun saveProfile(user: UserDto) {
        prefsRepo.loggedInUserId = user.userId
        prefsRepo.loggedInEmail = user.email.orEmpty()
        prefsRepo.loggedInName = user.name.orEmpty()
        prefsRepo.loggedInPhotoUrl = user.photoUrl.orEmpty()
        prefsRepo.loggedInRole = user.role

        val remoteBooks = user.selectedBooks
        if (!remoteBooks.isNullOrEmpty() && prefsRepo.selectedBooks.isEmpty()) {
            prefsRepo.selectedBooks = BookSelection.cap(remoteBooks)
        }
    }

    suspend fun syncBookSelection(userId: Int) {
        if (userId <= 0) return
        try {
            val current = service.getUser(userId)
            service.updateUser(userId, current.copy(selectedBooks = prefsRepo.selectedBooks))
        } catch (error: Exception) {
            Log.w("UserRepo", "syncBookSelection failed: ${error.message}")
        }
    }

    // Signs out locally right away, then revokes the session on the server if possible
    suspend fun signOut() {
        val refreshToken = tokenStore.refreshToken()
        tokenStore.clear()
        prefsRepo.clearUser()
        if (refreshToken != null) runCatching { authService.logout(RefreshBody(refreshToken)) }
    }

    // Permanently deletes the account on the server, then signs out locally
    suspend fun deleteAccount() {
        try {
            service.deleteAccount()
        } catch (error: Exception) {
            throw error.toAuthFailure()
        }
        tokenStore.clear()
        prefsRepo.clearUser()
    }
}
