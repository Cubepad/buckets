package com.cubepad.buckets.data.settings

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cubepad.buckets.di.SettingsStore
import com.cubepad.buckets.game.ScoringMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Settings in Preferences DataStore. Key names match the RN JSON fields for easy comparison. */
@Singleton
class SettingsRepository @Inject constructor(
    @param:SettingsStore private val dataStore: DataStore<Preferences>,
) {
    private val data: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) {
            Log.w(TAG, "Unable to read settings, using defaults", error)
            emit(emptyPreferences())
        } else {
            throw error
        }
    }

    val settings: Flow<AppSettings> = data.map { it.toAppSettings() }.distinctUntilChanged()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs -> prefs.write(transform(prefs.toAppSettings())) }
    }

    /** Data & Reset → Reset settings: every setting back to its default (categories and history untouched). */
    suspend fun resetToDefaults() = update { AppSettings() }

    /**
     * Delete all data: removes every stored setting (back to defaults). The legacy-migration flag is kept so the old
     * app's data (deleted at the same time) is never looked for again.
     */
    suspend fun clearAll() {
        dataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.legacyMigrationDone] = true
        }
    }

    suspend fun isLegacyMigrationDone(): Boolean = data.first()[Keys.legacyMigrationDone] ?: false

    suspend fun markLegacyMigrationDone() {
        dataStore.edit { it[Keys.legacyMigrationDone] = true }
    }

    private object Keys {
        val themeMode = stringPreferencesKey("themeMode")
        val useDynamicColor = booleanPreferencesKey("useDynamicColor")
        val hapticsEnabled = booleanPreferencesKey("hapticsEnabled")
        val soundEnabled = booleanPreferencesKey("soundEnabled")
        val vibrationEnabled = booleanPreferencesKey("vibrationEnabled")
        val autoStartTimerOnScore = booleanPreferencesKey("autoStartTimerOnScore")
        val scoringMode = stringPreferencesKey("scoringMode")
        val showLastScorerSummary = booleanPreferencesKey("showLastScorerSummary")
        val showEditHints = booleanPreferencesKey("showEditHints")
        val confirmDestructiveActions = booleanPreferencesKey("confirmDestructiveActions")
        val showScoreProgress = booleanPreferencesKey("showScoreProgress")
        val showHistoryCategoryFilters = booleanPreferencesKey("showHistoryCategoryFilters")
        val teamAName = stringPreferencesKey("teamAName")
        val teamBName = stringPreferencesKey("teamBName")
        val legacyMigrationDone = booleanPreferencesKey("legacyMigrationDone")
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeMode = ThemeMode.fromStorage(this[Keys.themeMode]),
            useDynamicColor = this[Keys.useDynamicColor] ?: defaults.useDynamicColor,
            hapticsEnabled = this[Keys.hapticsEnabled] ?: defaults.hapticsEnabled,
            soundEnabled = this[Keys.soundEnabled] ?: defaults.soundEnabled,
            vibrationEnabled = this[Keys.vibrationEnabled] ?: defaults.vibrationEnabled,
            autoStartTimerOnScore = this[Keys.autoStartTimerOnScore] ?: defaults.autoStartTimerOnScore,
            scoringMode = ScoringMode.fromStorage(this[Keys.scoringMode]),
            showLastScorerSummary = this[Keys.showLastScorerSummary] ?: defaults.showLastScorerSummary,
            showEditHints = this[Keys.showEditHints] ?: defaults.showEditHints,
            confirmDestructiveActions = this[Keys.confirmDestructiveActions] ?: defaults.confirmDestructiveActions,
            showScoreProgress = this[Keys.showScoreProgress] ?: defaults.showScoreProgress,
            showHistoryCategoryFilters = this[Keys.showHistoryCategoryFilters] ?: defaults.showHistoryCategoryFilters,
            teamAName = this[Keys.teamAName] ?: defaults.teamAName,
            teamBName = this[Keys.teamBName] ?: defaults.teamBName,
        )
    }

    private fun MutablePreferences.write(settings: AppSettings) {
        this[Keys.themeMode] = settings.themeMode.storageValue
        this[Keys.useDynamicColor] = settings.useDynamicColor
        this[Keys.hapticsEnabled] = settings.hapticsEnabled
        this[Keys.soundEnabled] = settings.soundEnabled
        this[Keys.vibrationEnabled] = settings.vibrationEnabled
        this[Keys.autoStartTimerOnScore] = settings.autoStartTimerOnScore
        this[Keys.scoringMode] = settings.scoringMode.storageValue
        this[Keys.showLastScorerSummary] = settings.showLastScorerSummary
        this[Keys.showEditHints] = settings.showEditHints
        this[Keys.confirmDestructiveActions] = settings.confirmDestructiveActions
        this[Keys.showScoreProgress] = settings.showScoreProgress
        this[Keys.showHistoryCategoryFilters] = settings.showHistoryCategoryFilters
        this[Keys.teamAName] = settings.teamAName
        this[Keys.teamBName] = settings.teamBName
    }

    private companion object {
        const val TAG = "SettingsRepository"
    }
}
