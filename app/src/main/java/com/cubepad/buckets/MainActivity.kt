package com.cubepad.buckets

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.ui.BucketsApp
import com.cubepad.buckets.ui.feedback.LocalFeedback
import com.cubepad.buckets.ui.feedback.rememberFeedback
import com.cubepad.buckets.ui.theme.BucketsTheme
import com.cubepad.buckets.ui.theme.isDark
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Keep the splash until settings are loaded and the one-time AsyncStorage migration has run.
        splashScreen.setKeepOnScreenCondition { viewModel.uiState.value is MainUiState.Loading }
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val settings = (state as? MainUiState.Ready)?.settings ?: return@setContent
            val darkTheme = settings.themeMode.isDark()

            // The in-app theme can differ from the system one, so system bar icons follow the app theme.
            DisposableEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }

            BucketsTheme(themeMode = settings.themeMode) {
                CompositionLocalProvider(
                    LocalFeedback provides rememberFeedback(settings.hapticsEnabled, settings.vibrationEnabled),
                ) {
                    BucketsApp()
                }
            }
        }
    }
}
