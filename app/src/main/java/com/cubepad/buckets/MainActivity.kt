package com.cubepad.buckets

import android.app.UiModeManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.data.settings.ThemeMode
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

            // Apply the in-app Light / Dark / System choice at the platform level too, so the window background,
            // splash, system dialogs and keyboard match the app instead of the system theme.
            LaunchedEffect(settings.themeMode) { applyNightMode(settings.themeMode) }

            val darkTheme = settings.themeMode.isDark()
            // System bar icons follow the app theme, not the system one.
            DisposableEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }

            BucketsTheme(themeMode = settings.themeMode, dynamicColor = settings.useDynamicColor) {
                CompositionLocalProvider(
                    LocalFeedback provides rememberFeedback(settings.hapticsEnabled, settings.vibrationEnabled),
                ) {
                    // Themed root surface: screen transitions cross-fade over the app's background, never over the
                    // window background of the other theme.
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                        BucketsApp()
                    }
                }
            }
        }
    }

    private fun applyNightMode(mode: ThemeMode) {
        val uiModeManager = getSystemService(UiModeManager::class.java) ?: return
        val nightMode = when (mode) {
            ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
        }
        // Persisted by the platform; setting the same value again is a no-op (no activity recreation).
        uiModeManager.setApplicationNightMode(nightMode)
    }
}
