package com.cubepad.buckets.game

/**
 * How baskets are counted on the scoreboard (Settings > Gameplay > Scoring). Only changes which quick-score buttons
 * are shown; scores, undo and saved games work the same in both modes.
 *
 * @property pointValues the quick-score buttons, in order.
 */
enum class ScoringMode(val storageValue: String, val pointValues: List<Int>) {
    /** Regulation scoring: +1 (free throw), +2, +3. The default, and the only mode before 2.0. */
    Regular("regular", listOf(1, 2, 3)),

    /** Streetball / pickup scoring in 1s and 2s (inside the arc = 1, beyond it = 2). */
    OnesAndTwos("ones_and_twos", listOf(1, 2)),
    ;

    companion object {
        fun fromStorage(value: String?): ScoringMode = entries.firstOrNull { it.storageValue == value } ?: Regular
    }
}
