package com.cubepad.buckets.game

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GameEngineTest {

    private val t0 = 1_795_795_200_000L // 2026-11-27T16:00:00Z
    private var nextId = 0
    private fun id() = "id-${nextId++}"

    private fun GameState.score(team: Team, points: Int, at: Long = t0, autoStart: Boolean = true) =
        GameEngine.score(this, team, points, at, autoStart, id())

    @Test
    fun `fresh game starts at 0-0 with default names and nothing to undo`() {
        val state = GameState.fresh("Team A", "Team B")
        assertThat(state.scoreA).isEqualTo(0)
        assertThat(state.scoreB).isEqualTo(0)
        assertThat(state.canUndo).isFalse()
        assertThat(state.lastScorer).isNull()
        assertThat(state.clock.isRunning).isFalse()
    }

    @Test
    fun `fresh game normalizes blank or long default names`() {
        val state = GameState.fresh("   ", "  A really long team name  ")
        assertThat(state.teamAName).isEqualTo("Team A")
        assertThat(state.teamBName).isEqualTo("A really long team")
    }

    @Test
    fun `scoring adds 1 2 and 3 points to the right team`() {
        val state = GameState()
            .score(Team.A, 1)
            .score(Team.A, 2)
            .score(Team.B, 3)
        assertThat(state.scoreA).isEqualTo(3)
        assertThat(state.scoreB).isEqualTo(3)
        assertThat(state.log.map { it.team to it.points })
            .containsExactly(Team.A to 1, Team.A to 2, Team.B to 3).inOrder()
    }

    @Test
    fun `score event records ISO timestamp with millis and elapsed clock seconds`() {
        val started = GameState().copy(clock = GameClock(accumulatedMs = 61_500))
        val state = started.score(Team.B, 2, at = t0, autoStart = false)
        val event = state.log.single()
        assertThat(event.timestamp).isEqualTo("2026-11-27T16:00:00.000Z")
        assertThat(event.elapsedSeconds).isEqualTo(61)
        assertThat(event.team).isEqualTo(Team.B)
    }

    @Test
    fun `auto start on - scoring starts a paused clock`() {
        val state = GameState().score(Team.A, 2, autoStart = true)
        assertThat(state.clock.isRunning).isTrue()
        assertThat(state.log.single().elapsedSeconds).isEqualTo(0)
    }

    @Test
    fun `auto start off - scoring leaves the clock paused (B1)`() {
        val state = GameState().score(Team.A, 2, autoStart = false)
        assertThat(state.clock.isRunning).isFalse()
    }

    @Test(expected = IllegalArgumentException::class)
    fun `non positive points are rejected`() {
        GameState().score(Team.A, 0)
    }

    @Test
    fun `undo removes only the last event and keeps the clock`() {
        val scored = GameState().score(Team.A, 2).score(Team.B, 3)
        val undone = GameEngine.undo(scored)
        assertThat(undone.scoreA).isEqualTo(2)
        assertThat(undone.scoreB).isEqualTo(0)
        assertThat(undone.clock).isEqualTo(scored.clock)
    }

    @Test
    fun `undo shows the previous scorer instead of clearing it (B10)`() {
        val scored = GameState().score(Team.A, 2).score(Team.B, 3)
        assertThat(scored.lastScorer?.team).isEqualTo(Team.B)
        val once = GameEngine.undo(scored)
        assertThat(once.lastScorer?.team).isEqualTo(Team.A)
        assertThat(once.lastScorer?.points).isEqualTo(2)
        val twice = GameEngine.undo(once)
        assertThat(twice.lastScorer).isNull()
        assertThat(twice.canUndo).isFalse()
    }

    @Test
    fun `undo on an empty game is a no-op`() {
        val state = GameState()
        assertThat(GameEngine.undo(state)).isSameInstanceAs(state)
    }

    @Test
    fun `new game resets scores log and clock but keeps team names`() {
        val state = GameEngine.rename(GameState(), Team.A, "Riverside")
            .score(Team.A, 3)
        val reset = GameEngine.newGame(state)
        assertThat(reset.scoreA).isEqualTo(0)
        assertThat(reset.log).isEmpty()
        assertThat(reset.clock).isEqualTo(GameClock.Reset)
        assertThat(reset.teamAName).isEqualTo("Riverside")
    }

    @Test
    fun `rename trims, cuts to 18 chars and falls back on blank`() {
        val renamed = GameEngine.rename(GameState(), Team.B, "  Hilltop Hoops Collective  ")
        assertThat(renamed.teamBName).isEqualTo("Hilltop Hoops Coll")
        assertThat(GameEngine.rename(renamed, Team.B, "   ").teamBName).isEqualTo("Team B")
    }

    @Test
    fun `changing defaults updates teams still using the old default (B2)`() {
        val state = GameState.fresh("Team A", "Team B")
        val updated = GameEngine.applyDefaultNameChange(state, "Team A", "Team B", "Home", "Team B")
        assertThat(updated.teamAName).isEqualTo("Home")
        assertThat(updated.teamBName).isEqualTo("Team B")
    }

    @Test
    fun `changing defaults never overwrites an in-game rename (B2)`() {
        val state = GameEngine.rename(GameState.fresh("Team A", "Team B"), Team.A, "Riverside")
        val updated = GameEngine.applyDefaultNameChange(state, "Team A", "Team B", "Home", "Away")
        assertThat(updated.teamAName).isEqualTo("Riverside")
        assertThat(updated.teamBName).isEqualTo("Away")
    }

    @Test
    fun `toggle and reset timer`() {
        val running = GameEngine.toggleTimer(GameState(), t0)
        assertThat(running.clock.isRunning).isTrue()
        val paused = GameEngine.toggleTimer(running, t0 + 5_000)
        assertThat(paused.clock.elapsedSeconds(t0 + 99_000)).isEqualTo(5)
        assertThat(GameEngine.resetTimer(paused).clock).isEqualTo(GameClock.Reset)
    }
}
