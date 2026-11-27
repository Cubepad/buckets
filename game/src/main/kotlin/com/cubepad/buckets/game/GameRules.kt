package com.cubepad.buckets.game

/** Rules and limits ported 1:1 from `utils/gameHistory.ts` and `ScoreCard.tsx`. */
object GameRules {
    const val MAX_TEAM_NAME_LENGTH = 18
    const val MAX_CATEGORY_NAME_LENGTH = 22

    /** The quick-score buttons on the scoreboard: +1 / +2 / +3. */
    val POINT_VALUES: List<Int> = listOf(1, 2, 3)

    fun defaultTeamName(team: Team): String = "Team ${team.name}"

    /**
     * `getTeamDisplayName`: trim, cut to [MAX_TEAM_NAME_LENGTH] (UTF-16 units, same as JS `slice`),
     * and fall back to "Team A" / "Team B" when empty.
     */
    fun teamDisplayName(value: String, team: Team): String =
        value.trim().take(MAX_TEAM_NAME_LENGTH).ifEmpty { defaultTeamName(team) }

    /** Fraction used by the lead bar: |A - B| / (A + B), 0 when nobody has scored. */
    fun leadProgress(scoreA: Int, scoreB: Int): Float {
        val total = scoreA + scoreB
        if (total <= 0) return 0f
        return kotlin.math.abs(scoreA - scoreB).toFloat() / total
    }

    /** The leading/winning team, or null for a tie. */
    fun leader(scoreA: Int, scoreB: Int): Team? = when {
        scoreA > scoreB -> Team.A
        scoreB > scoreA -> Team.B
        else -> null
    }
}
