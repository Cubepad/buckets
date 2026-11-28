package com.cubepad.buckets.ui.settings

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cubepad.buckets.data.DataEraser
import com.cubepad.buckets.data.backup.BackupFormatException
import com.cubepad.buckets.data.backup.BackupRepository
import com.cubepad.buckets.data.game.GameRepository
import com.cubepad.buckets.data.settings.AppSettings
import com.cubepad.buckets.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One-off results shown as a snackbar on the Settings screen. */
sealed interface SettingsMessage {
    data class Exported(val games: Int) : SettingsMessage
    data class Imported(val imported: Int, val skipped: Int) : SettingsMessage
    data object ExportFailed : SettingsMessage
    data object ImportNotABackup : SettingsMessage
    data object ImportFailed : SettingsMessage
    data object AllDataDeleted : SettingsMessage
}

/** Settings screen state and actions. Null settings until they have loaded. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val gameRepository: GameRepository,
    private val backupRepository: BackupRepository,
    private val dataEraser: DataEraser,
) : ViewModel() {

    val settings: StateFlow<AppSettings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val messageChannel = Channel<SettingsMessage>(Channel.BUFFERED)
    val messages: Flow<SettingsMessage> = messageChannel.receiveAsFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    fun resetSettings() {
        viewModelScope.launch { settingsRepository.resetToDefaults() }
    }

    fun clearHistory() {
        viewModelScope.launch { gameRepository.clearAll() }
    }

    fun suggestedExportFileName(): String = backupRepository.suggestedFileName()

    fun exportGames(uri: Uri) {
        viewModelScope.launch {
            val message = try {
                SettingsMessage.Exported(backupRepository.export(uri))
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Export failed", e)
                SettingsMessage.ExportFailed
            }
            messageChannel.send(message)
        }
    }

    fun importGames(uri: Uri) {
        viewModelScope.launch {
            val message = try {
                backupRepository.import(uri).let { SettingsMessage.Imported(it.imported, it.skipped) }
            } catch (e: BackupFormatException) {
                Log.i(TAG, "Import rejected: ${e.message}")
                SettingsMessage.ImportNotABackup
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Import failed", e)
                SettingsMessage.ImportFailed
            }
            messageChannel.send(message)
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            dataEraser.deleteAllData()
            messageChannel.send(SettingsMessage.AllDataDeleted)
        }
    }

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}
