package com.cubepad.buckets.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Scoreboard
import androidx.compose.ui.graphics.vector.ImageVector
import com.cubepad.buckets.R
import kotlinx.serialization.Serializable

/** Type-safe routes: one per RN screen (MIGRATION_PLAN.md §1). None of them take arguments, like the RN routes. */
sealed interface Screen {
    @Serializable data object Scoreboard : Screen
    @Serializable data object History : Screen
    @Serializable data object Categories : Screen
    @Serializable data object Settings : Screen
    @Serializable data object TeamNames : Screen
    @Serializable data object Haptics : Screen
    @Serializable data object Appearance : Screen
    @Serializable data object Gameplay : Screen
    @Serializable data object Data : Screen
    @Serializable data object About : Screen
}

/** The three bottom tabs of the RN `NativeTabs`. */
enum class TopLevelDestination(
    val screen: Screen,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    @param:StringRes val label: Int,
) {
    Scoreboard(Screen.Scoreboard, Icons.Filled.Scoreboard, Icons.Outlined.Scoreboard, R.string.tab_scoreboard),
    History(Screen.History, Icons.Filled.History, Icons.Outlined.History, R.string.tab_history),
    Categories(Screen.Categories, Icons.Filled.Folder, Icons.Outlined.Folder, R.string.tab_categories),
}
