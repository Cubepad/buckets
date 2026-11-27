package com.cubepad.buckets.game

data class GameCategory(
    val id: String,
    val name: String,
    val description: String,
)

/** `DEFAULT_CATEGORIES` from the RN app, in the same order. */
object DefaultCategories {
    const val FALLBACK_ID = "pickup"
    const val FALLBACK_NAME = "Pickup Games"
    const val CUSTOM_DESCRIPTION = "Custom category"

    val all: List<GameCategory> = listOf(
        GameCategory("pickup", "Pickup Games", "Casual play sessions"),
        GameCategory("tournament", "Tournaments", "Competitive matchups"),
        GameCategory("duel", "1v1 Battles", "Head-to-head challenge"),
        GameCategory("league", "League", "Season play"),
    )

    val fallback: GameCategory get() = all.first()
}
