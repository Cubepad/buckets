package com.cubepad.buckets.data.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cubepad.buckets.core.TimeSource
import com.cubepad.buckets.data.DataEraser
import com.cubepad.buckets.data.db.BucketsDatabase
import com.cubepad.buckets.data.game.ActiveGameRepository
import com.cubepad.buckets.data.game.CategoryRepository
import com.cubepad.buckets.data.game.GameRepository
import com.cubepad.buckets.data.legacy.LegacyAsyncStorageReader
import com.cubepad.buckets.data.settings.SettingsRepository
import com.cubepad.buckets.game.DefaultCategories
import com.cubepad.buckets.game.GameClock
import com.cubepad.buckets.game.GameState
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.ScoreEvent
import com.cubepad.buckets.game.Team
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** Export / import through real files, and Settings > Delete all data. */
@RunWith(AndroidJUnit4::class)
class BackupAndEraseTest {

    @get:Rule val tmp = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val time = TimeSource { 1_800_000_000_000L }
    private lateinit var db: BucketsDatabase
    private lateinit var games: GameRepository
    private lateinit var categories: CategoryRepository
    private lateinit var backup: BackupRepository

    private fun game(id: String, scoreA: Int) = SavedGame(
        id = id,
        createdAtEpochMs = 1_000L + scoreA,
        dateLabel = "Nov 27, 2026",
        duration = "01:00",
        teamAName = "Riverside",
        teamBName = "Hilltop",
        scoreA = scoreA,
        scoreB = 1,
        categoryId = "pickup",
        categoryName = "Pickup Games",
        scoreLog = listOf(ScoreEvent("$id-e", Team.B, 1, "2026-11-27T15:48:20.000Z", 10)),
    )

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, BucketsDatabase::class.java).allowMainThreadQueries().build()
        games = GameRepository(db.dao())
        categories = CategoryRepository(db.dao())
        backup = BackupRepository(context, db.dao(), time)
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        context.deleteDatabase(LegacyAsyncStorageReader.DATABASE_NAME)
    }

    @Test
    fun `export to a file and import into an empty app restores games and categories`() = runBlocking<Unit> {
        games.save(game("g1", 10))
        games.save(game("g2", 20))
        categories.add("Summer", "Outdoor runs")
        val file = Uri.fromFile(tmp.newFile("buckets.json"))

        assertThat(backup.export(file)).isEqualTo(2)

        // A different, empty install.
        val other = Room.inMemoryDatabaseBuilder(context, BucketsDatabase::class.java).allowMainThreadQueries().build()
        val otherBackup = BackupRepository(context, other.dao(), time)
        val result = otherBackup.import(file)

        assertThat(result).isEqualTo(BackupRepository.ImportResult(imported = 2, skipped = 0))
        assertThat(GameRepository(other.dao()).games.first()).isEqualTo(games.games.first())
        assertThat(CategoryRepository(other.dao()).categories.first().map { it.name }).contains("Summer")

        // Importing the same file again adds nothing.
        assertThat(otherBackup.import(file)).isEqualTo(BackupRepository.ImportResult(imported = 0, skipped = 2))
        other.close()
    }

    @Test
    fun `suggested file name uses the date`() {
        assertThat(backup.suggestedFileName()).matches("buckets-games-\\d{4}-\\d{2}-\\d{2}\\.json")
    }

    @Test
    fun `delete all data erases games, categories, settings, the live game and the old app's database`() = runBlocking<Unit> {
        val settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { tmp.root.resolve("s.preferences_pb") })
        val active = ActiveGameRepository(PreferenceDataStoreFactory.create(scope = scope) { tmp.root.resolve("g.preferences_pb") })
        games.save(game("g1", 10))
        categories.add("Summer", "Outdoor runs")
        settings.update { it.copy(teamAName = "Riverside", hapticsEnabled = false) }
        settings.markLegacyMigrationDone()
        active.save(
            GameState(
                teamAName = "Riverside",
                log = listOf(ScoreEvent("e", Team.A, 3, "2026-11-27T15:48:20.000Z", 1)),
                clock = GameClock().start(1_000),
            ),
        )
        active.markAlive(2_000)
        val legacy = context.getDatabasePath(LegacyAsyncStorageReader.DATABASE_NAME)
        legacy.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(legacy, null).close()

        // Subscribe before deleting: `cleared` doesn't replay.
        val cleared = async(start = CoroutineStart.UNDISPATCHED) { active.cleared.first() }
        DataEraser(context, db, settings, active).deleteAllData()

        assertThat(games.games.first()).isEmpty()
        assertThat(categories.categories.first()).isEqualTo(DefaultCategories.all)
        assertThat(settings.settings.first().teamAName).isEqualTo("Team A")
        assertThat(settings.settings.first().hapticsEnabled).isTrue()
        assertThat(settings.isLegacyMigrationDone()).isTrue()
        assertThat(active.load()).isNull()
        assertThat(active.lastAliveEpochMs()).isNull()
        assertThat(legacy.exists()).isFalse()
        cleared.await()
    }
}
