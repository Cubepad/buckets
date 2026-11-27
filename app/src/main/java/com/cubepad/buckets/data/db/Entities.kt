package com.cubepad.buckets.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    /** Display order (index in the RN array). */
    val position: Int,
)

/**
 * A saved game. The category is denormalized (id + name) and has no foreign key on purpose: history shows
 * exactly what the RN app showed, even for games whose category no longer exists.
 */
@Entity(tableName = "games", indices = [Index("createdAtEpochMs")])
data class GameEntity(
    @PrimaryKey val id: String,
    val createdAtEpochMs: Long,
    val dateLabel: String,
    val duration: String,
    val teamAName: String,
    val teamBName: String,
    val scoreA: Int,
    val scoreB: Int,
    val categoryId: String,
    val categoryName: String,
)

/**
 * One score-log entry. The primary key is (gameId, seq), not the event id: saving the same live game twice
 * (allowed, B6) produces two games that share event ids.
 */
@Entity(
    tableName = "score_events",
    primaryKeys = ["gameId", "seq"],
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("gameId")],
)
data class ScoreEventEntity(
    val gameId: String,
    val seq: Int,
    val eventId: String,
    /** "A" or "B". */
    val team: String,
    val points: Int,
    val timestamp: String,
    val elapsedSeconds: Int?,
)

data class GameWithEvents(
    @Embedded val game: GameEntity,
    @Relation(parentColumn = "id", entityColumn = "gameId")
    val events: List<ScoreEventEntity>,
)
