package com.cubepad.buckets.game

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GameStatsTest {

    private fun e(team: Team, points: Int, seconds: Int?) = ScoreEvent("id", team, points, "t", seconds)

    @Test
    fun `score flow starts at 0-0 and follows the game clock`() {
        val stats = GameStats.from(listOf(e(Team.A, 2, 10), e(Team.B, 3, 40), e(Team.A, 1, 75)))
        assertThat(stats.xIsSeconds).isTrue()
        assertThat(stats.flow).containsExactly(
            GameStats.FlowPoint(0, 0, 0),
            GameStats.FlowPoint(10, 2, 0),
            GameStats.FlowPoint(40, 2, 3),
            GameStats.FlowPoint(75, 3, 3),
        ).inOrder()
        assertThat(stats.maxX).isEqualTo(75)
        assertThat(stats.maxScore).isEqualTo(3)
    }

    @Test
    fun `largest lead per team is the first time it reached its maximum`() {
        val stats = GameStats.from(
            listOf(
                e(Team.A, 3, 5), e(Team.A, 2, 10), // A by 5 (5-0)
                e(Team.B, 1, 20),
                e(Team.A, 1, 30), // A by 5 again (6-1): not a new maximum
                e(Team.B, 3, 40), e(Team.B, 3, 50), e(Team.B, 3, 60), // B leads 10-6, by 4
            ),
        )
        assertThat(stats.largestLeadA).isEqualTo(GameStats.Lead(Team.A, 5, 5, 0, 10))
        assertThat(stats.largestLeadB).isEqualTo(GameStats.Lead(Team.B, 4, 6, 10, 60))
    }

    @Test
    fun `games without reliable clock times are spaced by basket number`() {
        val missing = GameStats.from(listOf(e(Team.A, 2, null), e(Team.B, 2, 30)))
        assertThat(missing.xIsSeconds).isFalse()
        assertThat(missing.flow.map { it.x }).containsExactly(0, 1, 2).inOrder()

        val clockNeverStarted = GameStats.from(listOf(e(Team.A, 2, 0), e(Team.A, 2, 0)))
        assertThat(clockNeverStarted.xIsSeconds).isFalse()

        val backwards = GameStats.from(listOf(e(Team.A, 2, 50), e(Team.B, 2, 10)))
        assertThat(backwards.xIsSeconds).isFalse()
    }

    @Test
    fun `empty and tied games have no leads`() {
        val empty = GameStats.from(emptyList())
        assertThat(empty.hasScores).isFalse()
        assertThat(empty.largestLeadA).isNull()
        assertThat(empty.largestLeadB).isNull()

        val tied = GameStats.from(listOf(e(Team.A, 2, 1), e(Team.B, 2, 2)))
        assertThat(tied.largestLead(Team.A)).isEqualTo(GameStats.Lead(Team.A, 2, 2, 0, 1))
        assertThat(tied.largestLead(Team.B)).isNull()
    }

    @Test
    fun `scoring modes keep regular as the default`() {
        assertThat(ScoringMode.fromStorage(null)).isEqualTo(ScoringMode.Regular)
        assertThat(ScoringMode.fromStorage("nonsense")).isEqualTo(ScoringMode.Regular)
        assertThat(ScoringMode.fromStorage("ones_and_twos").pointValues).containsExactly(1, 2).inOrder()
        assertThat(ScoringMode.Regular.pointValues).isEqualTo(GameRules.POINT_VALUES)
    }
}
