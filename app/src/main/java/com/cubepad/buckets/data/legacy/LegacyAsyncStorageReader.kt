package com.cubepad.buckets.data.legacy

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Reads raw values from the React Native AsyncStorage database left behind by the RN version of the app
 * (`@react-native-async-storage/async-storage` 2.x legacy backend, `AsyncStorage_useNextStorage=false`).
 */
class LegacyAsyncStorageReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    /** True if the RN app left a database on this device. */
    fun exists(): Boolean = context.getDatabasePath(DATABASE_NAME).exists()

    /**
     * Returns the stored value for each of [keys] that exists, or null when there is no legacy database.
     * Opened read-write (not read-only) so SQLite can apply a pending write-ahead log; nothing is modified.
     */
    fun read(keys: List<String>): Map<String, String>? {
        val file = context.getDatabasePath(DATABASE_NAME)
        if (!file.exists()) return null
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            val placeholders = keys.joinToString(",") { "?" }
            db.rawQuery(
                "SELECT $KEY_COLUMN, $VALUE_COLUMN FROM $TABLE WHERE $KEY_COLUMN IN ($placeholders)",
                keys.toTypedArray(),
            ).use { cursor ->
                buildMap {
                    while (cursor.moveToNext()) {
                        val key = cursor.getString(0) ?: continue
                        val value = cursor.getString(1) ?: continue
                        put(key, value)
                    }
                }
            }
        }
    }

    companion object {
        const val DATABASE_NAME = "RKStorage"
        const val TABLE = "catalystLocalStorage"
        const val KEY_COLUMN = "key"
        const val VALUE_COLUMN = "value"
    }
}
