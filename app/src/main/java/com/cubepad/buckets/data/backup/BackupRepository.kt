package com.cubepad.buckets.data.backup

import android.content.Context
import android.net.Uri
import com.cubepad.buckets.core.TimeSource
import com.cubepad.buckets.data.db.BucketsDao
import com.cubepad.buckets.data.db.eventEntities
import com.cubepad.buckets.data.db.toDomain
import com.cubepad.buckets.data.db.toEntities
import com.cubepad.buckets.data.db.toEntity
import com.cubepad.buckets.game.CategoryRules
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Export / import of saved games and categories as a [BackupCodec] file. The file location comes from the system
 * file picker (Storage Access Framework), so the app needs no storage permission and only touches the one file
 * the user chose. Nothing is sent anywhere.
 */
@Singleton
class BackupRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: BucketsDao,
    private val timeSource: TimeSource,
) {
    /** Suggested file name, e.g. `buckets-games-2026-11-28.json`. */
    fun suggestedFileName(): String {
        val date = DateTimeFormatter.ISO_LOCAL_DATE.format(
            Instant.ofEpochMilli(timeSource.nowEpochMs()).atZone(ZoneId.systemDefault()),
        )
        return "buckets-games-$date.json"
    }

    /** Writes every saved game and category to [uri]. Returns the number of games exported. */
    suspend fun export(uri: Uri): Int = withContext(Dispatchers.IO) {
        val games = dao.observeGames().first().map { it.toDomain() }
        val categories = CategoryRules.effective(dao.getCategories().map { it.toDomain() })
        val text = BackupCodec.encode(categories, games, timeSource.nowEpochMs())
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Can't open $uri")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        games.size
    }

    /**
     * Adds the games in the file at [uri] to history. Games already present (same id) are skipped, so importing the
     * same file twice is harmless. Categories from the file that don't exist yet are added after the current ones.
     *
     * @throws BackupFormatException if the file isn't a readable Buckets backup.
     */
    suspend fun import(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val chunk = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(chunk)
                if (read < 0) break
                out.write(chunk, 0, read)
                if (out.size() > BackupCodec.MAX_FILE_BYTES) throw BackupFormatException("File is too large")
            }
            out.toByteArray()
        } ?: throw IOException("Can't open $uri")
        val decoded = BackupCodec.decode(bytes.toString(Charsets.UTF_8))

        val current = CategoryRules.effective(dao.getCategories().map { it.toDomain() })
        val currentIds = current.map { it.id }.toSet()
        val merged = current + decoded.categories.filter { it.id !in currentIds }
        val inserted = dao.importBackup(
            categories = merged.toEntities(),
            games = decoded.games.map { it.toEntity() to it.eventEntities() },
        )
        ImportResult(imported = inserted, skipped = decoded.games.size - inserted)
    }

    data class ImportResult(val imported: Int, val skipped: Int)
}
