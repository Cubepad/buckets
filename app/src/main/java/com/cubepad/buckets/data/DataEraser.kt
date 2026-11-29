package com.cubepad.buckets.data

import android.content.Context
import android.util.Log
import com.cubepad.buckets.data.db.BucketsDatabase
import com.cubepad.buckets.data.game.ActiveGameRepository
import com.cubepad.buckets.data.legacy.LegacyAsyncStorageReader
import com.cubepad.buckets.data.settings.SettingsRepository
import com.cubepad.buckets.ui.share.ResultShare
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Settings > Data > Delete all data. Removes everything the app stores on the device:
 * - every saved game and its score log, and all custom categories (the defaults come back);
 * - every setting, including default team names;
 * - the game in progress (scores, team names, clock);
 * - the old React Native app's leftover database (`RKStorage`), if the device has one;
 * - the last shared result image in the app's cache.
 * The database is then compacted so deleted rows don't linger in the file.
 */
@Singleton
class DataEraser @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: BucketsDatabase,
    private val settingsRepository: SettingsRepository,
    private val activeGameRepository: ActiveGameRepository,
) {
    suspend fun deleteAllData() = withContext(Dispatchers.IO) {
        database.dao().deleteEverything()
        runCatching {
            database.openHelper.writableDatabase.apply {
                query("PRAGMA wal_checkpoint(TRUNCATE)").close()
                execSQL("VACUUM")
            }
        }.onFailure { Log.w(TAG, "Database compaction skipped", it) }
        settingsRepository.clearAll()
        context.deleteDatabase(LegacyAsyncStorageReader.DATABASE_NAME)
        File(context.cacheDir, ResultShare.SHARED_DIR).deleteRecursively()
        // Last, so the scoreboard resets after the settings it reads its default names from.
        activeGameRepository.clear()
    }

    private companion object {
        const val TAG = "DataEraser"
    }
}
