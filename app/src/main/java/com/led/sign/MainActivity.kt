package com.led.sign

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.led.sign.data.LedPreferences
import com.led.sign.ui.screens.MainScreen
import com.led.sign.ui.screens.ThemeSettingsScreen
import com.led.sign.ui.state.MainViewModel
import com.led.sign.ui.theme.LEDSignTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val preferences = LedPreferences(applicationContext)
        viewModel = ViewModelProvider(
            this,
            MainViewModelFactory(preferences),
        )[MainViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = if (uiState.settings.followSystem) {
                systemDark
            } else {
                uiState.settings.darkTheme ?: systemDark
            }
            var showThemeSettings by rememberSaveable { mutableStateOf(false) }

            LEDSignTheme(
                darkTheme = darkTheme,
                seedColor = uiState.seedColor,
                dynamicColor = uiState.settings.dynamicColor,
                contrastLevel = uiState.settings.contrastLevel,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    if (showThemeSettings) {
                        ThemeSettingsScreen(
                            darkTheme = darkTheme,
                            followSystem = uiState.settings.followSystem,
                            seedColor = uiState.seedColor,
                            contrastLevel = uiState.settings.contrastLevel,
                            dynamicColor = uiState.settings.dynamicColor,
                            onSeedColorChange = viewModel::setSeedColor,
                            onDynamicColorChange = viewModel::setDynamicColor,
                            onContrastLevelChange = viewModel::setContrastLevel,
                            onDarkThemeChange = viewModel::setDarkTheme,
                            onFollowSystemChange = viewModel::setFollowSystem,
                            onBack = { showThemeSettings = false },
                        )
                    } else {
                        MainScreen(
                            state = uiState,
                            onConfigChange = viewModel::updateConfig,
                            onShowEmojiChange = viewModel::setShowEmoji,
                            onImportConfig = viewModel::applyImported,
                            onNavigateToTheme = { showThemeSettings = true },
                        )
                    }
                }
            }
        }
    }
}

private class MainViewModelFactory(
    private val preferences: LedPreferences,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(preferences) as T
    }
}
