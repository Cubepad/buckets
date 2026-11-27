package com.cubepad.buckets.data.game

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cubepad.buckets.di.ActiveGameStore
import com.cubepad.buckets.game.GameState
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists the in-progress scoreboard game so it survives rotation, process death and the app being
 * swiped away. The RN app kept it only in memory.
 */
@Singleton
class ActiveGameRepository @Inject constructor(
    @param:ActiveGameStore private val dataStore: DataStore<Preferences>,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun load(): GameState? = try {
        dataStore.data.first()[KEY]?.let { json.decodeFromString(GameState.serializer(), it) }
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        Log.w(TAG, "Discarding unreadable in-progress game", e)
        null
    }

    suspend fun save(state: GameState) {
        dataStore.edit { it[KEY] = json.encodeToString(GameState.serializer(), state) }
    }

    private companion object {
        const val TAG = "ActiveGameRepository"
        val KEY = stringPreferencesKey("activeGame")
    }
}
