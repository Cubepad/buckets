package com.cubepad.buckets.data.legacy

import android.util.Log
import com.cubepad.buckets.core.TimeSource
import com.cubepad.buckets.data.db.BucketsDao
import com.cubepad.buckets.data.db.eventEntities
import com.cubepad.buckets.data.db.toEntities
import com.cubepad.buckets.data.db.toEntity
import com.cubepad.buckets.data.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LegacyMigrationResult {
    data object AlreadyDone : LegacyMigrationResult
    data object NoLegacyData : LegacyMigrationResult
    data class Migrated(val games: Int, val categories: Int, val settings: Boolean) : LegacyMigrationResult
    data object Failed : LegacyMigrationResult
}

/**
 * One-time import of the RN app's AsyncStorage data into Room + DataStore on the first launch of the native app.
 *
 * - Runs at most once: the "done" flag is set even if the import fails, so a broken legacy database can never
 *   cause a crash loop. Problems are logged and the app continues with empty/default data.
 * - The legacy database is left untouched on disk.
 */
@Singleton
class LegacyMigrator @Inject constructor(
    private val reader: LegacyAsyncStorageReader,
    private val settingsRepository: SettingsRepository,
    private val dao: BucketsDao,
    private val timeSource: TimeSource,
) {
    private val parser = LegacyDataParser()
    private val mutex = Mutex()

    suspend fun migrateIfNeeded(): LegacyMigrationResult = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (settingsRepository.isLegacyMigrationDone()) return@withContext LegacyMigrationResult.AlreadyDone
            val result = try {
                migrate()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Legacy AsyncStorage migration failed; continuing without legacy data", e)
                LegacyMigrationResult.Failed
            }
            settingsRepository.markLegacyMigrationDone()
            Log.i(TAG, "Legacy migration: $result")
            result
        }
    }

    private suspend fun migrate(): LegacyMigrationResult {
        val raw = reader.read(LegacyKeys.ALL) ?: return LegacyMigrationResult.NoLegacyData

        val settings = raw[LegacyKeys.SETTINGS]?.let { value ->
            parser.parseSettings(value).also { if (it == null) Log.w(TAG, "Ignoring malformed legacy settings") }
        }
        val categories = raw[LegacyKeys.CATEGORIES]?.let { value ->
            parser.parseCategories(value).also { if (it == null) Log.w(TAG, "Legacy categories empty/malformed, using defaults") }
        }
        val games = raw[LegacyKeys.HISTORY]?.let { parser.parseGames(it, timeSource.nowEpochMs()) }.orEmpty()

        val inserted = dao.importLegacy(
            categories = categories?.toEntities(),
            games = games.map { it.toEntity() to it.eventEntities() },
        )
        if (settings != null) settingsRepository.update { settings }

        return LegacyMigrationResult.Migrated(
            games = inserted,
            categories = categories?.size ?: 0,
            settings = settings != null,
        )
    }

    private companion object {
        const val TAG = "LegacyMigrator"
    }
}
