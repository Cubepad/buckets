package com.cubepad.buckets.data.game

import com.cubepad.buckets.data.db.BucketsDao
import com.cubepad.buckets.data.db.eventEntities
import com.cubepad.buckets.data.db.toDomain
import com.cubepad.buckets.data.db.toEntity
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.game.SavedGame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Saved game history (the `@buckets/history` key in the RN app), newest first. */
@Singleton
class GameRepository @Inject constructor(
    private val dao: BucketsDao,
) {
    val games: Flow<List<SavedGame>> = dao.observeGames().map { rows -> rows.map { it.toDomain() } }

    /**
     * Quick team names for the rename dialog: names used in saved games, most recent first, without the
     * default "Team A" / "Team B".
     */
    fun recentTeamNames(limit: Int = 12): Flow<List<String>> =
        dao.observeRecentTeamNames(limit + 2).map { names ->
            names.filter { it !in DEFAULT_NAMES }.take(limit)
        }

    suspend fun save(game: SavedGame): Boolean = dao.insertGameWithEvents(game.toEntity(), game.eventEntities())

    suspend fun delete(gameId: String) = dao.deleteGame(gameId)

    suspend fun clearAll() = dao.deleteAllGames()

    suspend fun setCategory(gameId: String, category: GameCategory) =
        dao.setGameCategory(gameId, category.id, category.name)

    private companion object {
        val DEFAULT_NAMES = setOf(GameRules.defaultTeamName(Team.A), GameRules.defaultTeamName(Team.B))
    }
}
