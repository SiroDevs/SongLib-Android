package com.songlib

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.data.repos.ThemeMode
import com.songlib.core.data.repos.ThemeRepo
import com.songlib.core.design_system.theme.AppTheme
import com.songlib.core.network.auth.KeycloakAuthStateStore
import com.songlib.navigation.AppNavHost
import com.songlib.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var prefsRepo: PrefsRepo

    @Inject
    lateinit var authStateStore: KeycloakAuthStateStore

    private val authorizationServiceDelegate = lazy { AuthorizationService(this) }
    private val authorizationService by authorizationServiceDelegate
    private var signInCallback: (() -> Unit)? = null
    private var signInErrorCallback: ((String) -> Unit)? = null

    private val authorizationLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result -> handleAuthorizationResult(result.resultCode, result.data) }

    fun launchSignIn(callback: () -> Unit, onError: (String) -> Unit = {}) {
        val issuer = BuildConfig.KeycloakIssuerUrl.trimEnd('/')
        val clientId = BuildConfig.KeycloakClientId
        if (issuer.isBlank() || clientId.isBlank()) {
            onError(getString(R.string.keycloak_config_missing))
            return
        }

        AuthorizationServiceConfiguration.fetchFromIssuer(Uri.parse(issuer)) { serviceConfig, error ->
            runOnUiThread {
                if (serviceConfig == null || error != null) {
                    onError(getString(R.string.keycloak_discovery_failed))
                    return@runOnUiThread
                }

                signInCallback = callback
                signInErrorCallback = onError
                val request = AuthorizationRequest.Builder(
                    serviceConfig,
                    clientId,
                    ResponseTypeValues.CODE,
                    Uri.parse("$packageName:/oauth2redirect"),
                )
                    .setScope("openid profile email")
                    .build()
                authorizationLauncher.launch(authorizationService.getAuthorizationRequestIntent(request))
            }
        }
    }

    private fun handleAuthorizationResult(resultCode: Int, data: android.content.Intent?) {
        val response = AuthorizationResponse.fromIntent(data)
        val error = AuthorizationException.fromIntent(data)
        if (resultCode != Activity.RESULT_OK || response == null) {
            finishSignInWithError(
                if (resultCode == Activity.RESULT_CANCELED) {
                    getString(R.string.keycloak_sign_in_cancelled)
                } else {
                    getString(R.string.keycloak_sign_in_failed)
                }
            )
            return
        }
        if (error != null) {
            finishSignInWithError(getString(R.string.keycloak_sign_in_failed))
            return
        }

        authorizationService.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse, tokenError ->
            if (tokenResponse?.accessToken.isNullOrBlank() || tokenError != null) {
                finishSignInWithError(getString(R.string.keycloak_token_exchange_failed))
                return@performTokenRequest
            }

            val authState = AuthState(response.request.configuration)
            authState.update(response, null)
            authState.update(requireNotNull(tokenResponse), null)
            try {
                authStateStore.save(authState)
            } catch (_: Exception) {
                finishSignInWithError(getString(R.string.keycloak_token_exchange_failed))
                return@performTokenRequest
            }
            signInCallback?.invoke()
            signInCallback = null
            signInErrorCallback = null
        }
    }

    private fun finishSignInWithError(message: String) {
        signInErrorCallback?.invoke(message)
        signInCallback = null
        signInErrorCallback = null
    }

    override fun onDestroy() {
        if (authorizationServiceDelegate.isInitialized()) authorizationService.dispose()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (!authStateStore.hasSavedState()) prefsRepo.clearUser()

        val mainViewModel: MainViewModel by viewModels()
        splashScreen.setKeepOnScreenCondition { !mainViewModel.isReady.value }

        setContent {
            val themeRepo: ThemeRepo = hiltViewModel()
            val isDarkTheme = when (themeRepo.selectedTheme) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            AppTheme(useDarkTheme = isDarkTheme) {
                AppNavHost(
                    themeRepo = themeRepo,
                    prefsRepo = prefsRepo,
                    mainViewModel = mainViewModel,
                    onSignInRequest = { onResult, onError -> launchSignIn(onResult, onError) },
                )
            }
        }
    }
}
