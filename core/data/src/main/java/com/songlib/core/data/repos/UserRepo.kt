package com.songlib.core.data.repos

import android.util.Log
import com.songlib.core.network.auth.KeycloakAuthStateStore
import com.songlib.core.network.services.SongLibService
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepo @Inject constructor(
    private val service: SongLibService,
    private val prefsRepo: PrefsRepo,
    private val authStateStore: KeycloakAuthStateStore,
) {
    suspend fun loginOrRegister(): Int {
        val user = try {
            service.createAuthSession()
        } catch (error: Exception) {
            authStateStore.clear()
            throw error
        }

        prefsRepo.loggedInUserId = user.userId
        prefsRepo.loggedInEmail = user.email.orEmpty()
        prefsRepo.loggedInName = user.name.orEmpty()
        prefsRepo.loggedInPhotoUrl = user.photoUrl.orEmpty()
        prefsRepo.loggedInRole = user.role

        val remoteBooks = user.selectedBooks
        if (!remoteBooks.isNullOrEmpty() && prefsRepo.selectedBooks.isEmpty()) {
            prefsRepo.selectedBooks = BookSelection.cap(remoteBooks)
        }
        return user.userId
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

    fun signOut() {
        authStateStore.clear()
        prefsRepo.clearUser()
    }
}
