package com.cubepad.buckets.data.game

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cubepad.buckets.data.db.BucketsDatabase
import com.cubepad.buckets.game.DefaultCategories
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.ScoreEvent
import com.cubepad.buckets.game.Team
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepositoryTest {

    private lateinit var db: BucketsDatabase
    private lateinit var games: GameRepository
    private lateinit var categories: CategoryRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, BucketsDatabase::class.java).allowMainThreadQueries().build()
        games = GameRepository(db.dao())
        categories = CategoryRepository(db.dao())
    }

    @After
    fun tearDown() = db.close()

    private fun game(id: String, createdAt: Long, categoryId: String = "pickup", categoryName: String = "Pickup Games") =
        SavedGame(
            id = id,
            createdAtEpochMs = createdAt,
            dateLabel = "Nov 27, 2026",
            duration = "01:00",
            teamAName = "Team A",
            teamBName = "Team B",
            scoreA = 3,
            scoreB = 2,
            categoryId = categoryId,
            categoryName = categoryName,
            scoreLog = listOf(
                ScoreEvent("same-id", Team.A, 3, "2026-11-27T16:00:00.000Z", 5),
                ScoreEvent("other", Team.B, 2, "2026-11-27T16:00:10.000Z", 15),
            ),
        )

    @Test
    fun `games come back newest first with their score log in order`() = runBlocking<Unit> {
        games.save(game("old", 1_000))
        games.save(game("new", 2_000))
        val all = games.games.first()
        assertThat(all.map { it.id }).containsExactly("new", "old").inOrder()
        assertThat(all.first().scoreLog.map { it.points }).containsExactly(3, 2).inOrder()
    }

    @Test
    fun `saving the same live game twice keeps both (event ids may repeat)`() = runBlocking<Unit> {
        games.save(game("g1", 1_000))
        games.save(game("g2", 2_000))
        assertThat(games.games.first().flatMap { it.scoreLog }).hasSize(4)
    }

    @Test
    fun `delete and clear remove games and their events`() = runBlocking<Unit> {
        games.save(game("g1", 1_000))
        games.save(game("g2", 2_000))
        games.delete("g1")
        assertThat(games.games.first().map { it.id }).containsExactly("g2")
        games.clearAll()
        assertThat(games.games.first()).isEmpty()
        assertThat(db.dao().gameCount()).isEqualTo(0)
    }

    @Test
    fun `recent team names are distinct, most recent first, without the defaults`() = runBlocking<Unit> {
        games.save(game("g1", 1_000).copy(teamAName = "Riverside", teamBName = "Hilltop"))
        games.save(game("g2", 2_000).copy(teamAName = "Downtown", teamBName = "Team B"))
        games.save(game("g3", 3_000).copy(teamAName = "Team A", teamBName = "Riverside"))

        assertThat(games.recentTeamNames().first()).containsExactly("Riverside", "Downtown", "Hilltop").inOrder()
        assertThat(games.recentTeamNames(limit = 1).first()).containsExactly("Riverside")
    }

    @Test
    fun `empty category table shows the defaults`() = runBlocking<Unit> {
        assertThat(categories.categories.first()).isEqualTo(DefaultCategories.all)
    }

    @Test
    fun `adding a category prepends it with a unique id`() = runBlocking<Unit> {
        assertThat(categories.add("League", "")).isTrue()
        val list = categories.categories.first()
        assertThat(list.first().id).isEqualTo("league-2")
        assertThat(list.first().description).isEqualTo("Custom category")
        assertThat(list).hasSize(5)
        assertThat(categories.add("   ", "x")).isFalse()
    }

    @Test
    fun `renaming a category updates the name shown on its games`() = runBlocking<Unit> {
        games.save(game("g1", 1_000, "duel", "1v1 Battles"))
        games.save(game("g2", 2_000, "pickup", "Pickup Games"))
        categories.update("duel", "Head to Head", "1 on 1")
        val byId = games.games.first().associateBy { it.id }
        assertThat(byId.getValue("g1").categoryName).isEqualTo("Head to Head")
        assertThat(byId.getValue("g1").categoryId).isEqualTo("duel")
        assertThat(byId.getValue("g2").categoryName).isEqualTo("Pickup Games")
    }

    @Test
    fun `deleting a category moves its games to the chosen replacement`() = runBlocking<Unit> {
        games.save(game("g1", 1_000, "duel", "1v1 Battles"))
        categories.delete("duel", replacementId = "league")
        assertThat(categories.categories.first().map { it.id }).doesNotContain("duel")
        val moved = games.games.first().single()
        assertThat(moved.categoryId).isEqualTo("league")
        assertThat(moved.categoryName).isEqualTo("League")
    }

    @Test
    fun `games saved after the categories were loaded survive a category edit (B3)`() = runBlocking<Unit> {
        categories.categories.first() // "open the Categories tab"
        games.save(game("late", 5_000))
        categories.update("league", "Rec League", "")
        categories.delete("tournament", null)
        assertThat(games.games.first().map { it.id }).containsExactly("late")
    }

    @Test
    fun `changing a game's category`() = runBlocking<Unit> {
        games.save(game("g1", 1_000))
        games.setCategory("g1", DefaultCategories.all[3])
        assertThat(games.games.first().single().categoryName).isEqualTo("League")
    }
}
