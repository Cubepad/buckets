package com.cubepad.buckets.game

/**
 * A completed game in history (`SavedGame` in the RN app).
 *
 * @property createdAtEpochMs machine-sortable creation time (newest first in history).
 * @property dateLabel the date text shown on the card. Legacy games keep the exact label they were saved with.
 * @property duration "MM:SS" text shown on the card.
 * @property categoryName denormalized copy shown on the card, kept in sync on category rename / delete.
 * @property scoreLog chronological (oldest first).
 */
data class SavedGame(
    val id: String,
    val createdAtEpochMs: Long,
    val dateLabel: String,
    val duration: String,
    val teamAName: String,
    val teamBName: String,
    val scoreA: Int,
    val scoreB: Int,
    val categoryId: String,
    val categoryName: String,
    val scoreLog: List<ScoreEvent>,
) {
    val winner: Team? get() = GameRules.leader(scoreA, scoreB)
}
