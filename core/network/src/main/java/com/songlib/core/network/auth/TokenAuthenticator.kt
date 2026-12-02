package com.songlib.core.network.auth

import com.songlib.core.network.dtos.RefreshBody
import com.songlib.core.network.services.AuthService
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

// Refreshes the access token and retries once when the API answers 401
@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenStore: AuthTokenStore,
    private val authService: AuthService,
) : Authenticator {

    @Synchronized
    override fun authenticate(route: Route?, response: Response): Request? {
        val sentToken = response.request.header(AUTHORIZATION_HEADER)?.removePrefix(BEARER_PREFIX)
        if (sentToken == null || response.priorResponse != null) return null

        val currentToken = tokenStore.accessToken()
        if (currentToken != null && currentToken != sentToken) return retryWith(response.request, currentToken)

        val refreshToken = tokenStore.refreshToken() ?: return null
        val refreshed = try {
            authService.refreshTokens(RefreshBody(refreshToken)).execute()
        } catch (_: IOException) {
            return null
        }

        val tokens = refreshed.body()
        if (refreshed.isSuccessful && tokens != null) {
            tokenStore.save(tokens.accessToken, tokens.refreshToken)
            return retryWith(response.request, tokens.accessToken)
        }
        if (refreshed.code() == HTTP_UNAUTHORIZED) tokenStore.clear()
        return null
    }

    private fun retryWith(request: Request, accessToken: String): Request =
        request.newBuilder().header(AUTHORIZATION_HEADER, "$BEARER_PREFIX$accessToken").build()

    private companion object {
        const val AUTHORIZATION_HEADER = "Authorization"
        const val BEARER_PREFIX = "Bearer "
        const val HTTP_UNAUTHORIZED = 401
    }
}
