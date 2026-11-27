package com.cubepad.buckets.game

import kotlinx.serialization.Serializable

/**
 * The live (in-progress) game on the scoreboard. Immutable; [GameEngine] produces new states.
 *
 * The RN app kept a parallel stack of score snapshots next to the score log. Both were always pushed and popped
 * together, so here the scores are derived from the log, which removes that duplication.
 */
@Serializable
data class GameState(
    val teamAName: String = GameRules.defaultTeamName(Team.A),
    val teamBName: String = GameRules.defaultTeamName(Team.B),
    val log: List<ScoreEvent> = emptyList(),
    val clock: GameClock = GameClock.Reset,
) {
    val scoreA: Int get() = scoreOf(Team.A)
    val scoreB: Int get() = scoreOf(Team.B)

    /** Undo is available while there is at least one score event (`scoreHistory.length > 1` in RN). */
    val canUndo: Boolean get() = log.isNotEmpty()

    /** The most recent scoring event, shown in the "Last Scorer" summary. Undo reveals the previous one (B10). */
    val lastScorer: ScoreEvent? get() = log.lastOrNull()

    fun teamName(team: Team): String = when (team) {
        Team.A -> teamAName
        Team.B -> teamBName
    }

    fun score(team: Team): Int = scoreOf(team)

    private fun scoreOf(team: Team): Int = log.sumOf { if (it.team == team) it.points else 0 }

    companion object {
        /** A brand-new game using the default team names from settings. */
        fun fresh(defaultTeamAName: String, defaultTeamBName: String): GameState = GameState(
            teamAName = GameRules.teamDisplayName(defaultTeamAName, Team.A),
            teamBName = GameRules.teamDisplayName(defaultTeamBName, Team.B),
        )
    }
}
