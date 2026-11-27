package com.cubepad.buckets.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.cubepad.buckets.game.Team

/**
 * Each team owns one color family everywhere in the app (score panel, buttons, lead bar, history, game log):
 * Team A = primary, Team B = tertiary. Both come from the (dynamic) color scheme, so contrast is guaranteed.
 */
@Immutable
data class TeamPalette(
    val container: Color,
    val onContainer: Color,
    val accent: Color,
    val onAccent: Color,
)

val Team.palette: TeamPalette
    @Composable
    @ReadOnlyComposable
    get() {
        val c = MaterialTheme.colorScheme
        return when (this) {
            Team.A -> TeamPalette(c.primaryContainer, c.onPrimaryContainer, c.primary, c.onPrimary)
            Team.B -> TeamPalette(c.tertiaryContainer, c.onTertiaryContainer, c.tertiary, c.onTertiary)
        }
    }
