package com.cubepad.buckets.game

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Pure state transitions for the live game (`app/(tabs)/index.tsx` in the RN app). */
object GameEngine {

    /** Same shape as JS `Date.prototype.toISOString()`, which always includes milliseconds. */
    private val isoFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    fun isoTimestamp(epochMs: Long): String = isoFormatter.format(Instant.ofEpochMilli(epochMs))

    /**
     * Adds [points] for [team] and logs the event.
     *
     * @param autoStartTimer the "Auto-start timer on score input" setting. When off, scoring leaves the
     *   clock alone (the RN app ignored the switch, see B1).
     */
    fun score(
        state: GameState,
        team: Team,
        points: Int,
        nowEpochMs: Long,
        autoStartTimer: Boolean,
        eventId: String,
    ): GameState {
        require(points > 0) { "points must be positive" }
        val clock = if (autoStartTimer) state.clock.start(nowEpochMs) else state.clock
        val event = ScoreEvent(
            id = eventId,
            team = team,
            points = points,
            timestamp = isoTimestamp(nowEpochMs),
            elapsedSeconds = clock.elapsedSeconds(nowEpochMs),
        )
        return state.copy(log = state.log + event, clock = clock)
    }

    /** Removes the most recent score event. The clock is not affected. */
    fun undo(state: GameState): GameState =
        if (state.log.isEmpty()) state else state.copy(log = state.log.dropLast(1))

    /** Scores, log and clock reset. Team names are kept, like the RN app. */
    fun newGame(state: GameState): GameState = state.copy(log = emptyList(), clock = GameClock.Reset)

    fun toggleTimer(state: GameState, nowEpochMs: Long): GameState =
        state.copy(clock = state.clock.toggle(nowEpochMs))

    fun resetTimer(state: GameState): GameState = state.copy(clock = GameClock.Reset)

    /** Per-game rename from the scoreboard: empty input falls back to "Team A" / "Team B". */
    fun rename(state: GameState, team: Team, draft: String): GameState {
        val name = GameRules.teamDisplayName(draft, team)
        return when (team) {
            Team.A -> state.copy(teamAName = name)
            Team.B -> state.copy(teamBName = name)
        }
    }

    /**
     * The default team names in Settings changed. The RN app overwrote the live names on any settings change,
     * which lost in-game renames (B2). Now a team follows the new default only while it still shows the old default.
     */
    fun applyDefaultNameChange(
        state: GameState,
        oldDefaultA: String,
        oldDefaultB: String,
        newDefaultA: String,
        newDefaultB: String,
    ): GameState {
        fun follow(current: String, old: String, new: String, team: Team): String =
            if (current == GameRules.teamDisplayName(old, team)) GameRules.teamDisplayName(new, team) else current
        return state.copy(
            teamAName = follow(state.teamAName, oldDefaultA, newDefaultA, Team.A),
            teamBName = follow(state.teamBName, oldDefaultB, newDefaultB, Team.B),
        )
    }
}
