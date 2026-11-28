package com.cubepad.buckets.data.game

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cubepad.buckets.di.ActiveGameStore
import com.cubepad.buckets.game.GameState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists the in-progress scoreboard game so it survives rotation, process death and the app being
 * swiped away (the clock is paused at the moment the app stopped running). The RN app kept it only in memory.
 */
@Singleton
class ActiveGameRepository @Inject constructor(
    @param:ActiveGameStore private val dataStore: DataStore<Preferences>,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _cleared = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits after [clear], so the scoreboard drops the game it holds in memory. */
    val cleared: SharedFlow<Unit> = _cleared.asSharedFlow()

    /** Delete all data: removes the in-progress game and the clock heartbeat. */
    suspend fun clear() {
        dataStore.edit { it.clear() }
        _cleared.emit(Unit)
    }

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

    /**
     * Heartbeat written while the game clock runs and the app process is alive. When the app is closed (process
     * gone), the next launch pauses the clock at this time instead of counting the time the app wasn't running.
     */
    suspend fun markAlive(epochMs: Long) {
        dataStore.edit { it[LAST_ALIVE] = epochMs }
    }

    suspend fun lastAliveEpochMs(): Long? = try {
        dataStore.data.first()[LAST_ALIVE]
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        null
    }

    private companion object {
        const val TAG = "ActiveGameRepository"
        val KEY = stringPreferencesKey("activeGame")
        val LAST_ALIVE = longPreferencesKey("lastAliveEpochMs")
    }
}
