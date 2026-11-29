package com.cubepad.buckets.game

/**
 * Stats derived from a game's score log (oldest first): the score flow for the chart and each team's largest lead.
 * Pure and cheap; computed on demand, nothing extra is stored.
 */
data class GameStats(
    /** Score after every basket, starting with 0-0. */
    val flow: List<FlowPoint>,
    /** True when [FlowPoint.x] is game-clock seconds; false when it's the basket number (old games without times). */
    val xIsSeconds: Boolean,
    val largestLeadA: Lead?,
    val largestLeadB: Lead?,
) {
    /** @property x game-clock seconds, or the basket number when [xIsSeconds] is false. */
    data class FlowPoint(val x: Int, val scoreA: Int, val scoreB: Int)

    /** A team's biggest lead and the score when it first reached it. */
    data class Lead(val team: Team, val points: Int, val scoreA: Int, val scoreB: Int, val elapsedSeconds: Int?)

    val hasScores: Boolean get() = flow.size > 1
    val maxX: Int get() = flow.maxOfOrNull { it.x } ?: 0
    val maxScore: Int get() = flow.maxOfOrNull { maxOf(it.scoreA, it.scoreB) } ?: 0

    fun largestLead(team: Team): Lead? = if (team == Team.A) largestLeadA else largestLeadB

    companion object {
        fun from(log: List<ScoreEvent>): GameStats {
            // Use the game clock for the x axis only if every basket has a time and the times never go backwards
            // (legacy games may lack them); otherwise space baskets evenly.
            val times = log.map { it.elapsedSeconds }
            val useSeconds = log.isNotEmpty() &&
                times.all { it != null && it >= 0 } &&
                times.zipWithNext().all { (a, b) -> a!! <= b!! } &&
                (times.last() ?: 0) > 0

            val flow = ArrayList<FlowPoint>(log.size + 1)
            flow += FlowPoint(0, 0, 0)
            var a = 0
            var b = 0
            var leadA: Lead? = null
            var leadB: Lead? = null
            log.forEachIndexed { index, event ->
                if (event.team == Team.A) a += event.points else b += event.points
                flow += FlowPoint(if (useSeconds) event.elapsedSeconds!! else index + 1, a, b)
                val margin = a - b
                if (margin > 0 && margin > (leadA?.points ?: 0)) leadA = Lead(Team.A, margin, a, b, event.elapsedSeconds)
                if (margin < 0 && -margin > (leadB?.points ?: 0)) leadB = Lead(Team.B, -margin, a, b, event.elapsedSeconds)
            }
            return GameStats(flow, useSeconds, leadA, leadB)
        }
    }
}
