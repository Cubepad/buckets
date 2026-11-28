package com.cubepad.buckets.data.legacy

import com.cubepad.buckets.data.settings.AppSettings
import com.cubepad.buckets.data.settings.ThemeMode
import com.cubepad.buckets.game.Team
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.ZoneOffset

/** Pure JVM tests for the AsyncStorage JSON parser. */
class LegacyDataParserTest {

    private val parser = LegacyDataParser(zone = ZoneOffset.UTC)
    private val now = 1_800_000_000_000L

    @Test
    fun `settings are parsed with every field`() {
        val settings = parser.parseSettings(LegacyFixtures.SETTINGS)!!
        assertThat(settings.themeMode).isEqualTo(ThemeMode.Dark)
        assertThat(settings.hapticsEnabled).isFalse()
        assertThat(settings.autoStartTimerOnScore).isFalse()
        assertThat(settings.showEditHints).isFalse()
        assertThat(settings.showHistoryCategoryFilters).isFalse()
        // Raw default names are kept as typed (the RN Team Names screen stored them untrimmed).
        assertThat(settings.teamAName).isEqualTo("Riverside ")
        assertThat(settings.teamBName).isEqualTo("")
    }

    @Test
    fun `partial or wrongly typed settings fall back to defaults per field`() {
        val settings = parser.parseSettings("""{"themeMode":"neon","hapticsEnabled":"yes","vibrationEnabled":false}""")!!
        assertThat(settings).isEqualTo(AppSettings(vibrationEnabled = false))
    }

    @Test
    fun `malformed settings return null`() {
        assertThat(parser.parseSettings("not json")).isNull()
        assertThat(parser.parseSettings("[]")).isNull()
        assertThat(parser.parseSettings("")).isNull()
    }

    @Test
    fun `categories keep order and drop duplicates and invalid entries`() {
        val parsed = parser.parseCategories(LegacyFixtures.CATEGORIES)!!
        assertThat(parsed.map { it.id }).containsExactly("summer-league", "pickup", "tournament", "duel", "league").inOrder()

        val messy = parser.parseCategories(
            """[{"id":"a","name":"A"},{"id":"a","name":"Dup"},{"name":"no id"},42,{"id":"b","name":"B","description":"x"}]""",
        )!!
        assertThat(messy.map { it.name }).containsExactly("A", "B").inOrder()
        assertThat(messy.first().description).isEmpty()
    }

    @Test
    fun `empty or malformed categories mean use the defaults`() {
        assertThat(parser.parseCategories("[]")).isNull()
        assertThat(parser.parseCategories("{}")).isNull()
        assertThat(parser.parseCategories("[[")).isNull()
    }

    @Test
    fun `games are parsed in the exact RN shape`() {
        val games = parser.parseGames(LegacyFixtures.HISTORY, now)
        assertThat(games).hasSize(3)

        val first = games[0]
        assertThat(first.id).isEqualTo("1795795200000-a1b2c3d4e5f6a")
        assertThat(first.createdAtEpochMs).isEqualTo(1_795_795_200_000L)
        assertThat(first.dateLabel).isEqualTo("Nov 27, 2026")
        assertThat(first.duration).isEqualTo("12:34")
        assertThat(first.teamAName).isEqualTo("Riverside")
        assertThat(first.scoreA).isEqualTo(5)
        assertThat(first.scoreB).isEqualTo(3)
        assertThat(first.categoryId).isEqualTo("summer-league")
        assertThat(first.categoryName).isEqualTo("Summer League")
        assertThat(first.scoreLog.map { it.team to it.points })
            .containsExactly(Team.A to 2, Team.B to 3, Team.A to 3).inOrder()
        assertThat(first.scoreLog[1].elapsedSeconds).isEqualTo(60)
        assertThat(first.scoreLog[1].timestamp).isEqualTo("2026-11-27T15:49:20.000Z")
    }

    @Test
    fun `missing optional fields get the RN display fallbacks`() {
        val old = parser.parseGames(LegacyFixtures.HISTORY, now)[2]
        assertThat(old.duration).isEqualTo("40:00")
        assertThat(old.categoryId).isEqualTo("pickup")
        assertThat(old.categoryName).isEqualTo("Pickup Games")
        assertThat(old.scoreLog).isEmpty()
    }

    @Test
    fun `one broken game or event does not drop the others`() {
        val raw = """[
          {"id":"1795795200000-aaaaaaaaaaaaa","scoreA":"7","scoreB":2.0,"scoreLog":[{"team":"C","points":2},{"team":"B","points":-1},{"team":"B","points":2}]},
          "garbage",
          null,
          {"scoreA":1}
        ]"""
        val games = parser.parseGames(raw, now)
        assertThat(games).hasSize(2)
        assertThat(games[0].scoreA).isEqualTo(7)
        assertThat(games[0].scoreB).isEqualTo(2)
        assertThat(games[0].scoreLog.map { it.team }).containsExactly(Team.B)
        assertThat(games[0].teamAName).isEqualTo("Team A")
        // No id at all: a stable synthetic id and an ordering timestamp are generated.
        assertThat(games[1].id).isEqualTo("legacy-3")
        assertThat(games[1].createdAtEpochMs).isEqualTo(now - 3)
    }

    @Test
    fun `creation time falls back to the date label, then the first log timestamp`() {
        val raw = """[
          {"id":"x1","date":"Nov 25, 2026"},
          {"id":"x2","date":"??","scoreLog":[{"id":"e","team":"A","points":1,"timestamp":"2026-01-02T03:04:05.000Z"}]}
        ]"""
        val games = parser.parseGames(raw, now)
        assertThat(games[0].createdAtEpochMs).isEqualTo(1_795_608_000_000L) // 2026-11-25T12:00Z
        assertThat(games[1].createdAtEpochMs).isEqualTo(1_767_323_045_000L)
    }

    @Test
    fun `non array history yields no games`() {
        assertThat(parser.parseGames("{}", now)).isEmpty()
        assertThat(parser.parseGames("oops", now)).isEmpty()
    }
}
