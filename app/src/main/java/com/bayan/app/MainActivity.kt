 package com.bayan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bayan.app.data.repository.AppSettings
import com.bayan.app.data.repository.SettingsRepository
import com.bayan.app.ui.navigation.BayanNavHost
import com.bayan.app.ui.screens.splash.SplashScreen
import com.bayan.app.ui.theme.Background
import com.bayan.app.ui.theme.BayanTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settings
                .collectAsState(initial = AppSettings())
            val darkTheme = when (settings.darkMode) {
                1    -> false
                2    -> true
                else -> isSystemInDarkTheme()
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                BayanTheme(darkTheme = darkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Background,
                    ) {
                        val showSplash = remember { mutableStateOf(true) }
                        if (showSplash.value) {
                            SplashScreen(onFinished = { showSplash.value = false })
                        } else {
                            BayanNavHost()
                        }
                    }
                }
            }
        }
    }
}
