package com.cubepad.buckets.data.db

import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.ScoreEvent
import com.cubepad.buckets.game.Team

fun CategoryEntity.toDomain() = GameCategory(id = id, name = name, description = description)

fun List<GameCategory>.toEntities(): List<CategoryEntity> =
    mapIndexed { index, c -> CategoryEntity(id = c.id, name = c.name, description = c.description, position = index) }

fun GameWithEvents.toDomain(): SavedGame = SavedGame(
    id = game.id,
    createdAtEpochMs = game.createdAtEpochMs,
    dateLabel = game.dateLabel,
    duration = game.duration,
    teamAName = game.teamAName,
    teamBName = game.teamBName,
    scoreA = game.scoreA,
    scoreB = game.scoreB,
    categoryId = game.categoryId,
    categoryName = game.categoryName,
    scoreLog = events.sortedBy { it.seq }.mapNotNull { it.toDomain() },
)

private fun ScoreEventEntity.toDomain(): ScoreEvent? {
    val team = Team.fromCode(team) ?: return null
    return ScoreEvent(id = eventId, team = team, points = points, timestamp = timestamp, elapsedSeconds = elapsedSeconds)
}

fun SavedGame.toEntity() = GameEntity(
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
)

fun SavedGame.eventEntities(): List<ScoreEventEntity> = scoreLog.mapIndexed { index, e ->
    ScoreEventEntity(
        gameId = id,
        seq = index,
        eventId = e.id,
        team = e.team.name,
        points = e.points,
        timestamp = e.timestamp,
        elapsedSeconds = e.elapsedSeconds,
    )
}
