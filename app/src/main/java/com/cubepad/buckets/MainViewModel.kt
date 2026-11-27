package com.cubepad.buckets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cubepad.buckets.data.legacy.LegacyMigrator
import com.cubepad.buckets.data.settings.AppSettings
import com.cubepad.buckets.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val settings: AppSettings) : MainUiState
}

/** Runs the one-time legacy migration, then exposes app-wide settings (theme, feedback). */
@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    migrator: LegacyMigrator,
) : ViewModel() {

    private val migrationDone = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            migrator.migrateIfNeeded()
            migrationDone.value = true
        }
    }

    val uiState: StateFlow<MainUiState> =
        combine(migrationDone, settingsRepository.settings) { done, settings ->
            if (done) MainUiState.Ready(settings) else MainUiState.Loading
        }.stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)
}
