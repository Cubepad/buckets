package com.cubepad.buckets.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
    /**
     * Strong mark for thin graphics on a surface (chart lines, dots, markers), chosen so the two teams always look
     * different: Team A's vivid blue vs Team B's light lavender (dark theme) or deep navy (light theme).
     */
    val mark: Color,
)

val Team.palette: TeamPalette
    @Composable
    @ReadOnlyComposable
    get() {
        val c = MaterialTheme.colorScheme
        val dark = c.surface.luminance() < 0.5f
        return when (this) {
            Team.A -> TeamPalette(c.primaryContainer, c.onPrimaryContainer, c.primary, c.onPrimary, mark = c.primaryContainer)
            Team.B -> TeamPalette(
                c.tertiaryContainer,
                c.onTertiaryContainer,
                c.tertiary,
                c.onTertiary,
                mark = if (dark) c.tertiary else c.tertiaryContainer,
            )
        }
    }
