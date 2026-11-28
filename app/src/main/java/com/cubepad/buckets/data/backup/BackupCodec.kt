package com.cubepad.buckets.data.backup

import com.cubepad.buckets.game.DefaultCategories
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.ScoreEvent
import com.cubepad.buckets.game.Team
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * The games backup file (Settings > Data > Export / Import): a small, versioned JSON document the user saves wherever
 * they like (Downloads, a USB drive, their own cloud folder) through the system file picker. The app never uploads it.
 *
 * Import is defensive: unknown fields are ignored, text is length-limited, invalid score-log entries are dropped and
 * implausible numbers are rejected, so a damaged or hand-edited file can't put bad data into the database.
 */
object BackupCodec {
    const val FORMAT = "buckets-games-backup"
    const val VERSION = 1
    const val MIME_TYPE = "application/json"

    /** Larger than any realistic history (tens of thousands of games); protects against huge or wrong files. */
    const val MAX_FILE_BYTES = 20L * 1024 * 1024
    private const val MAX_GAMES = 100_000
    private const val MAX_TEXT = 64
    private const val MAX_DESCRIPTION = 200
    private const val MAX_SCORE = 100_000

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun encode(categories: List<GameCategory>, games: List<SavedGame>, exportedAtEpochMs: Long): String =
        json.encodeToString(
            BackupFile.serializer(),
            BackupFile(
                exportedAtEpochMs = exportedAtEpochMs,
                categories = categories.map { BackupCategory(it.id, it.name, it.description) },
                games = games.map { it.toBackup() },
            ),
        )

    /** @throws BackupFormatException when [text] isn't a Buckets backup this version can read. */
    fun decode(text: String): Decoded {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: SerializationException) {
            throw BackupFormatException("Not a Buckets backup file", e)
        } catch (e: IllegalArgumentException) {
            throw BackupFormatException("Not a Buckets backup file", e)
        }
        if (file.format != FORMAT) throw BackupFormatException("Not a Buckets backup file")
        if (file.version > VERSION) throw BackupFormatException("Backup made by a newer version of Buckets")
        if (file.games.size > MAX_GAMES) throw BackupFormatException("Too many games")

        val categories = file.categories.mapNotNull { c ->
            val id = c.id.trim().take(MAX_TEXT)
            val name = c.name.trim().take(GameRules.MAX_CATEGORY_NAME_LENGTH)
            if (id.isEmpty() || name.isEmpty()) null else GameCategory(id, name, c.description.trim().take(MAX_DESCRIPTION))
        }.distinctBy { it.id }
        val games = file.games.mapNotNull { it.toDomainOrNull() }.distinctBy { it.id }
        return Decoded(categories, games)
    }

    data class Decoded(val categories: List<GameCategory>, val games: List<SavedGame>)

    private fun SavedGame.toBackup() = BackupGame(
        id = id,
        createdAtEpochMs = createdAtEpochMs,
        dateLabel = dateLabel,
        duration = duration,
        teamAName = teamAName,
        teamBName = teamBName,
        scoreA = scoreA,
        scoreB = scoreB,
        categoryId = categoryId,
        categoryName = categoryName,
        scoreLog = scoreLog.map { BackupEvent(it.id, it.team.name, it.points, it.timestamp, it.elapsedSeconds) },
    )

    private fun BackupGame.toDomainOrNull(): SavedGame? {
        val id = id.trim().take(MAX_TEXT)
        if (id.isEmpty() || scoreA !in 0..MAX_SCORE || scoreB !in 0..MAX_SCORE || createdAtEpochMs < 0) return null
        return SavedGame(
            id = id,
            createdAtEpochMs = createdAtEpochMs,
            dateLabel = dateLabel.take(MAX_TEXT),
            duration = duration.take(16),
            teamAName = GameRules.teamDisplayName(teamAName, Team.A),
            teamBName = GameRules.teamDisplayName(teamBName, Team.B),
            scoreA = scoreA,
            scoreB = scoreB,
            categoryId = categoryId.trim().take(MAX_TEXT).ifEmpty { DefaultCategories.FALLBACK_ID },
            categoryName = categoryName.trim().take(GameRules.MAX_CATEGORY_NAME_LENGTH).ifEmpty { DefaultCategories.FALLBACK_NAME },
            scoreLog = scoreLog.mapNotNull { e ->
                val team = Team.fromCode(e.team) ?: return@mapNotNull null
                if (e.points !in GameRules.POINT_VALUES) return@mapNotNull null
                ScoreEvent(
                    id = e.id.take(MAX_TEXT),
                    team = team,
                    points = e.points,
                    timestamp = e.timestamp.take(MAX_TEXT),
                    elapsedSeconds = e.elapsedSeconds?.takeIf { it >= 0 },
                )
            },
        )
    }
}

class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

@Serializable
private data class BackupFile(
    val format: String = BackupCodec.FORMAT,
    val version: Int = BackupCodec.VERSION,
    val exportedAtEpochMs: Long = 0,
    val categories: List<BackupCategory> = emptyList(),
    val games: List<BackupGame> = emptyList(),
)

@Serializable
private data class BackupCategory(val id: String, val name: String, val description: String = "")

@Serializable
private data class BackupGame(
    val id: String,
    val createdAtEpochMs: Long,
    val dateLabel: String = "",
    val duration: String = "00:00",
    @SerialName("teamAName") val teamAName: String = "",
    @SerialName("teamBName") val teamBName: String = "",
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val categoryId: String = "",
    val categoryName: String = "",
    val scoreLog: List<BackupEvent> = emptyList(),
)

@Serializable
private data class BackupEvent(
    val id: String = "",
    val team: String,
    val points: Int,
    val timestamp: String = "",
    val elapsedSeconds: Int? = null,
)
