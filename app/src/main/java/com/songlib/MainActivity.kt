package com.songlib

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import com.songlib.core.data.repos.PrefsRepo
import com.songlib.core.data.repos.ThemeMode
import com.songlib.core.data.repos.ThemeRepo
import com.songlib.core.design_system.theme.AppTheme
import com.songlib.core.network.auth.AuthTokenStore
import com.songlib.navigation.AppNavHost
import com.songlib.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var prefsRepo: PrefsRepo

    @Inject
    lateinit var authTokenStore: AuthTokenStore

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (!authTokenStore.hasSession()) prefsRepo.clearUser()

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
                    onExit = { finishAndRemoveTask() },
                )
            }
        }
    }
}
