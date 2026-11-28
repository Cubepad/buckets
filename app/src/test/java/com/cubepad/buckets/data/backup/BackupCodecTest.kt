package com.cubepad.buckets.data.backup

import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.ScoreEvent
import com.cubepad.buckets.game.Team
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {

    private val game = SavedGame(
        id = "1795795200000-a1b2c3d4e5f6a",
        createdAtEpochMs = 1_795_795_200_000,
        dateLabel = "Nov 27, 2026",
        duration = "12:34",
        teamAName = "Riverside",
        teamBName = "Hilltop",
        scoreA = 5,
        scoreB = 3,
        categoryId = "summer",
        categoryName = "Summer",
        scoreLog = listOf(
            ScoreEvent("e1", Team.A, 2, "2026-11-27T15:48:20.000Z", 0),
            ScoreEvent("e2", Team.B, 3, "2026-11-27T15:49:20.000Z", 60),
            ScoreEvent("e3", Team.A, 3, "2026-11-27T15:50:20.000Z", null),
        ),
    )
    private val categories = listOf(GameCategory("pickup", "Pickup Games", "Casual play sessions"), GameCategory("summer", "Summer", "Custom category"))

    @Test
    fun `export then import round-trips games and categories exactly`() {
        val text = BackupCodec.encode(categories, listOf(game), exportedAtEpochMs = 1L)
        val decoded = BackupCodec.decode(text)
        assertThat(decoded.games).containsExactly(game)
        assertThat(decoded.categories).isEqualTo(categories)
    }

    @Test
    fun `rejects files that are not Buckets backups`() {
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode("not json") }
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode("""{"format":"something-else","version":1}""") }
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode("[1,2,3]") }
    }

    @Test
    fun `rejects backups from a newer format version`() {
        assertThrows(BackupFormatException::class.java) {
            BackupCodec.decode("""{"format":"${BackupCodec.FORMAT}","version":${BackupCodec.VERSION + 1}}""")
        }
    }

    @Test
    fun `sanitizes hand-edited or hostile content`() {
        val text = """
            {"format":"${BackupCodec.FORMAT}","version":1,"extraField":true,
             "categories":[{"id":"","name":"No id"},{"id":"x","name":"   "},{"id":"ok","name":"OK"}],
             "games":[
               {"id":"g1","createdAtEpochMs":1,"teamAName":"  A very very long team name indeed  ","teamBName":"",
                "scoreA":4,"scoreB":2,"categoryId":"","categoryName":"",
                "scoreLog":[{"team":"C","points":2},{"team":"A","points":7},{"team":"A","points":2,"elapsedSeconds":-5},{"team":"B","points":1}]},
               {"id":"bad-score","createdAtEpochMs":1,"scoreA":-1,"scoreB":0},
               {"id":"  ","createdAtEpochMs":1},
               {"id":"g1","createdAtEpochMs":2}
             ]}
        """.trimIndent()
        val decoded = BackupCodec.decode(text)

        assertThat(decoded.categories.map { it.id }).containsExactly("ok")
        val g = decoded.games.single()
        assertThat(g.id).isEqualTo("g1")
        assertThat(g.teamAName).isEqualTo("A very very long t") // trimmed, 18 chars like in-app renames
        assertThat(g.teamBName).isEqualTo("Team B") // blank falls back to the default
        assertThat(g.categoryId).isEqualTo("pickup")
        assertThat(g.categoryName).isEqualTo("Pickup Games")
        // Unknown team and impossible points dropped; negative elapsed time cleared.
        assertThat(g.scoreLog.map { it.team to it.points }).containsExactly(Team.A to 2, Team.B to 1).inOrder()
        assertThat(g.scoreLog.first().elapsedSeconds).isNull()
    }
}
