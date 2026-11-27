package com.cubepad.buckets.data.legacy

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cubepad.buckets.core.TimeSource
import com.cubepad.buckets.data.db.BucketsDatabase
import com.cubepad.buckets.data.game.CategoryRepository
import com.cubepad.buckets.data.game.GameRepository
import com.cubepad.buckets.data.settings.SettingsRepository
import com.cubepad.buckets.data.settings.ThemeMode
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/**
 * End-to-end test of the one-time AsyncStorage → Room/DataStore migration against a real SQLite database
 * created exactly like `@react-native-async-storage/async-storage` 2.x does it.
 */
@RunWith(AndroidJUnit4::class)
class LegacyMigratorTest {

    @get:Rule val tmp = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: BucketsDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var migrator: LegacyMigrator

    @Before
    fun setUp() {
        context.deleteDatabase(LegacyAsyncStorageReader.DATABASE_NAME)
        db = Room.inMemoryDatabaseBuilder(context, BucketsDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { tmp.root.resolve("settings.preferences_pb") })
        migrator = LegacyMigrator(LegacyAsyncStorageReader(context), settings, db.dao(), TimeSource { 1_800_000_000_000L })
    }

    @After
    fun tearDown() {
        db.close()
        scope.cancel()
        context.deleteDatabase(LegacyAsyncStorageReader.DATABASE_NAME)
    }

    private fun writeLegacy(values: Map<String, String>, createTable: Boolean = true) {
        val file = context.getDatabasePath(LegacyAsyncStorageReader.DATABASE_NAME)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { legacy ->
            if (createTable) {
                legacy.execSQL("CREATE TABLE catalystLocalStorage (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
                values.forEach { (k, v) ->
                    legacy.execSQL("INSERT INTO catalystLocalStorage VALUES (?, ?)", arrayOf(k, v))
                }
            }
        }
    }

    @Test
    fun `migrates settings, categories and games from AsyncStorage`() = runBlocking<Unit> {
        writeLegacy(
            mapOf(
                LegacyKeys.SETTINGS to LegacyFixtures.SETTINGS,
                LegacyKeys.HISTORY to LegacyFixtures.HISTORY,
                LegacyKeys.CATEGORIES to LegacyFixtures.CATEGORIES,
                "@unrelated/key" to "ignored",
            ),
        )

        val result = migrator.migrateIfNeeded()

        assertThat(result).isEqualTo(LegacyMigrationResult.Migrated(games = 3, categories = 5, settings = true))
        val games = GameRepository(db.dao()).games.first()
        assertThat(games.map { it.id }).containsExactly(
            "1795795200000-a1b2c3d4e5f6a",
            "1795708800000-0f1e2d3c4b5a6",
            "1795622400000-ffffffffffff1",
        ).inOrder()
        assertThat(games.first().scoreLog).hasSize(3)
        assertThat(games.first().categoryName).isEqualTo("Summer League")

        val categories = CategoryRepository(db.dao()).categories.first()
        assertThat(categories.first().id).isEqualTo("summer-league")
        assertThat(categories).hasSize(5)

        val migratedSettings = settings.settings.first()
        assertThat(migratedSettings.themeMode).isEqualTo(ThemeMode.Dark)
        assertThat(migratedSettings.autoStartTimerOnScore).isFalse()
        assertThat(settings.isLegacyMigrationDone()).isTrue()
    }

    @Test
    fun `runs only once`() = runBlocking<Unit> {
        writeLegacy(mapOf(LegacyKeys.HISTORY to LegacyFixtures.HISTORY))
        assertThat(migrator.migrateIfNeeded()).isInstanceOf(LegacyMigrationResult.Migrated::class.java)
        GameRepository(db.dao()).clearAll()

        assertThat(migrator.migrateIfNeeded()).isEqualTo(LegacyMigrationResult.AlreadyDone)
        assertThat(GameRepository(db.dao()).games.first()).isEmpty()
    }

    @Test
    fun `missing legacy database is fine and marks migration done`() = runBlocking<Unit> {
        assertThat(migrator.migrateIfNeeded()).isEqualTo(LegacyMigrationResult.NoLegacyData)
        assertThat(settings.isLegacyMigrationDone()).isTrue()
        // Defaults stay in place.
        assertThat(CategoryRepository(db.dao()).categories.first().first().id).isEqualTo("pickup")
    }

    @Test
    fun `database without the AsyncStorage table does not crash`() = runBlocking<Unit> {
        writeLegacy(emptyMap(), createTable = false)
        assertThat(migrator.migrateIfNeeded()).isEqualTo(LegacyMigrationResult.Failed)
        assertThat(settings.isLegacyMigrationDone()).isTrue()
    }

    @Test
    fun `corrupt file does not crash`() = runBlocking<Unit> {
        val file = context.getDatabasePath(LegacyAsyncStorageReader.DATABASE_NAME)
        file.parentFile?.mkdirs()
        file.writeText("this is not a sqlite database")
        assertThat(migrator.migrateIfNeeded()).isEqualTo(LegacyMigrationResult.Failed)
        assertThat(settings.isLegacyMigrationDone()).isTrue()
    }

    @Test
    fun `malformed values are skipped but valid ones still migrate`() = runBlocking<Unit> {
        writeLegacy(
            mapOf(
                LegacyKeys.SETTINGS to "{broken",
                LegacyKeys.CATEGORIES to "[]",
                LegacyKeys.HISTORY to LegacyFixtures.HISTORY,
            ),
        )
        val result = migrator.migrateIfNeeded()
        assertThat(result).isEqualTo(LegacyMigrationResult.Migrated(games = 3, categories = 0, settings = false))
        assertThat(settings.settings.first().themeMode).isEqualTo(ThemeMode.System)
        assertThat(CategoryRepository(db.dao()).categories.first().map { it.id })
            .containsExactly("pickup", "tournament", "duel", "league").inOrder()
    }
}
