package com.cubepad.buckets.game

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.random.Random

class GameRulesTest {

    @Test
    fun `team display name`() {
        assertThat(GameRules.teamDisplayName("  Riverside ", Team.A)).isEqualTo("Riverside")
        assertThat(GameRules.teamDisplayName("", Team.B)).isEqualTo("Team B")
        assertThat(GameRules.teamDisplayName("x".repeat(30), Team.A)).hasLength(18)
    }

    @Test
    fun `lead progress is the share of the lead in total points`() {
        assertThat(GameRules.leadProgress(0, 0)).isEqualTo(0f)
        assertThat(GameRules.leadProgress(5, 5)).isEqualTo(0f)
        assertThat(GameRules.leadProgress(3, 1)).isEqualTo(0.5f)
        assertThat(GameRules.leadProgress(0, 4)).isEqualTo(1f)
    }

    @Test
    fun `leader and winner`() {
        assertThat(GameRules.leader(21, 18)).isEqualTo(Team.A)
        assertThat(GameRules.leader(3, 7)).isEqualTo(Team.B)
        assertThat(GameRules.leader(10, 10)).isNull()
    }

    @Test
    fun `saved game from live state`() {
        val now = 1_795_795_200_000L
        val state = GameState(teamAName = "  Riverside ", teamBName = "")
            .let { GameEngine.score(it, Team.A, 3, now - 754_000, autoStartTimer = true, eventId = "e1") }
        val game = SavedGameFactory.create(
            state = state,
            id = "g1",
            nowEpochMs = now,
            dateLabel = "Nov 27, 2026",
            category = DefaultCategories.fallback,
        )
        assertThat(game.teamAName).isEqualTo("Riverside")
        assertThat(game.teamBName).isEqualTo("Team B")
        assertThat(game.scoreA).isEqualTo(3)
        assertThat(game.duration).isEqualTo("12:34")
        assertThat(game.categoryId).isEqualTo("pickup")
        assertThat(game.categoryName).isEqualTo("Pickup Games")
        assertThat(game.scoreLog).hasSize(1)
        assertThat(game.winner).isEqualTo(Team.A)
    }

    @Test
    fun `ids look like RN ids and expose their timestamp`() {
        val id = RandomIdGenerator(Random(42)).newId(1_795_795_200_000L)
        assertThat(id).matches("1795795200000-[0-9a-f]{13}")
        assertThat(epochMsFromId(id)).isEqualTo(1_795_795_200_000L)
        assertThat(epochMsFromId("legacy")).isNull()
        assertThat(epochMsFromId("42-abc")).isNull()
    }
}
