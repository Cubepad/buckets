package com.cubepad.buckets.data.settings

import com.cubepad.buckets.game.ScoringMode

/** Theme choice from Settings → Appearance. Stored as "system" / "light" / "dark", same as the RN app. */
enum class ThemeMode(val storageValue: String) {
    System("system"),
    Light("light"),
    Dark("dark"),
    ;

    companion object {
        fun fromStorage(value: String?): ThemeMode = entries.firstOrNull { it.storageValue == value } ?: System
    }
}

/** All user settings (`AppSettings` in the RN app). Same names, defaults and meaning. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    /** Colour theme: false = Buckets brand colours (default), true = Material You colours from the wallpaper. New in 2.0. */
    val useDynamicColor: Boolean = false,
    val hapticsEnabled: Boolean = true,
    /** Kept for data compatibility only. The RN app had no UI for it and no sounds (B9). */
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val autoStartTimerOnScore: Boolean = true,
    /** Quick-score buttons: +1/+2/+3 (default) or streetball 1s and 2s. New in 2.0. */
    val scoringMode: ScoringMode = ScoringMode.Regular,
    val showLastScorerSummary: Boolean = true,
    val showEditHints: Boolean = true,
    val confirmDestructiveActions: Boolean = true,
    val showScoreProgress: Boolean = true,
    val showHistoryCategoryFilters: Boolean = true,
    /** Raw default name as typed in Settings → Team Names (may be blank; displayed via teamDisplayName). */
    val teamAName: String = "Team A",
    val teamBName: String = "Team B",
)
