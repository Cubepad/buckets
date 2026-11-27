package com.cubepad.buckets.game

/** `createSavedGame` from the RN app. */
object SavedGameFactory {
    fun create(
        state: GameState,
        id: String,
        nowEpochMs: Long,
        dateLabel: String,
        category: GameCategory,
    ): SavedGame = SavedGame(
        id = id,
        createdAtEpochMs = nowEpochMs,
        dateLabel = dateLabel,
        duration = DurationFormat.format(state.clock.elapsedSeconds(nowEpochMs)),
        teamAName = GameRules.teamDisplayName(state.teamAName, Team.A),
        teamBName = GameRules.teamDisplayName(state.teamBName, Team.B),
        scoreA = state.scoreA,
        scoreB = state.scoreB,
        categoryId = category.id,
        categoryName = category.name,
        scoreLog = state.log,
    )
}
