package com.cubepad.buckets.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Single DAO for the app's three small tables. Keeping everything in one DAO lets category edits
 * cascade into games inside a single transaction (this is what fixes the RN stale-overwrite data loss, B3).
 */
@Dao
abstract class BucketsDao {

    // region Games

    @Transaction
    @Query("SELECT * FROM games ORDER BY createdAtEpochMs DESC, id DESC")
    abstract fun observeGames(): Flow<List<GameWithEvents>>

    @Query("SELECT COUNT(*) FROM games")
    abstract suspend fun gameCount(): Int

    /** Distinct team names from saved games (either side), most recently played first. */
    @Query(
        """
        SELECT name FROM (
            SELECT teamAName AS name, createdAtEpochMs AS playedAt FROM games
            UNION ALL
            SELECT teamBName AS name, createdAtEpochMs AS playedAt FROM games
        )
        GROUP BY name
        ORDER BY MAX(playedAt) DESC, name ASC
        LIMIT :limit
        """,
    )
    abstract fun observeRecentTeamNames(limit: Int): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertGame(game: GameEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertEvents(events: List<ScoreEventEntity>)

    /** Returns false if a game with the same id already exists (it is left untouched). */
    @Transaction
    open suspend fun insertGameWithEvents(game: GameEntity, events: List<ScoreEventEntity>): Boolean {
        if (insertGame(game) == -1L) return false
        if (events.isNotEmpty()) insertEvents(events)
        return true
    }

    @Query("DELETE FROM games WHERE id = :gameId")
    abstract suspend fun deleteGame(gameId: String)

    @Query("DELETE FROM games")
    abstract suspend fun deleteAllGames()

    @Query("UPDATE games SET categoryId = :categoryId, categoryName = :categoryName WHERE id = :gameId")
    abstract suspend fun setGameCategory(gameId: String, categoryId: String, categoryName: String)

    // endregion

    // region Categories

    @Query("SELECT * FROM categories ORDER BY position ASC")
    abstract fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY position ASC")
    abstract suspend fun getCategories(): List<CategoryEntity>

    @Query("DELETE FROM categories")
    protected abstract suspend fun deleteAllCategories()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertCategories(categories: List<CategoryEntity>)

    @Query("UPDATE games SET categoryName = :name WHERE categoryId = :categoryId")
    protected abstract suspend fun renameCategoryInGames(categoryId: String, name: String)

    @Query("UPDATE games SET categoryId = :toId, categoryName = :toName WHERE categoryId = :fromId")
    protected abstract suspend fun reassignCategoryInGames(fromId: String, toId: String, toName: String)

    @Transaction
    open suspend fun replaceCategories(categories: List<CategoryEntity>) {
        deleteAllCategories()
        insertCategories(categories)
    }

    @Transaction
    open suspend fun replaceCategoriesAndRename(categories: List<CategoryEntity>, categoryId: String, name: String) {
        replaceCategories(categories)
        renameCategoryInGames(categoryId, name)
    }

    @Transaction
    open suspend fun replaceCategoriesAndReassign(
        categories: List<CategoryEntity>,
        fromId: String,
        toId: String,
        toName: String,
    ) {
        replaceCategories(categories)
        reassignCategoryInGames(fromId, toId, toName)
    }

    // endregion

    /** Delete all data: every saved game (score logs cascade) and category (empty table = the defaults). */
    @Transaction
    open suspend fun deleteEverything() {
        deleteAllGames()
        deleteAllCategories()
    }

    /**
     * Import from a backup file: [categories] replaces the category list (the caller merges it with the current
     * one); games whose id already exists are skipped. Returns the number of games inserted.
     */
    @Transaction
    open suspend fun importBackup(
        categories: List<CategoryEntity>,
        games: List<Pair<GameEntity, List<ScoreEventEntity>>>,
    ): Int = importLegacy(categories, games)

    /** One-time import of the legacy AsyncStorage data. Returns the number of games inserted. */
    @Transaction
    open suspend fun importLegacy(
        categories: List<CategoryEntity>?,
        games: List<Pair<GameEntity, List<ScoreEventEntity>>>,
    ): Int {
        if (categories != null) replaceCategories(categories)
        var inserted = 0
        for ((game, events) in games) {
            if (insertGameWithEvents(game, events)) inserted++
        }
        return inserted
    }
}
