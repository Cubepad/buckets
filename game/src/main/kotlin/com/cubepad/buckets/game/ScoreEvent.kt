package com.cubepad.buckets.game

import kotlinx.serialization.Serializable

/**
 * One entry of a game's score log (`ScoreLogEntry` in the RN app).
 *
 * @property timestamp ISO-8601 UTC wall-clock time of the tap.
 * @property elapsedSeconds game-clock seconds when the points were scored (optional in legacy data).
 */
@Serializable
data class ScoreEvent(
    val id: String,
    val team: Team,
    val points: Int,
    val timestamp: String,
    val elapsedSeconds: Int? = null,
)
