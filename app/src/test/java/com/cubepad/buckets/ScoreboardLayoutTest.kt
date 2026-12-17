package com.cubepad.buckets

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.scoreboard.LastScorer
import com.cubepad.buckets.ui.scoreboard.ScoreboardScreen
import com.cubepad.buckets.ui.scoreboard.ScoreboardUiState
import com.cubepad.buckets.ui.theme.BucketsTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Every scoreboard control must be fully visible without scrolling. Robolectric has no system bars, so the landscape
 * heights here are a phone's height minus its status and navigation bars (412 - 48 and 360 - 48), and the widths leave
 * out the navigation rail.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ScoreboardLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w800dp-h364dp-land-420dpi")
    fun phoneLandscapeShowsEveryControl() {
        show()
        assertAllControlsFullyVisible()
        compose.onNodeWithText("Last Scorer", substring = true).assertFullyVisible()
    }

    @Test
    @Config(qualifiers = "w680dp-h312dp-land-xhdpi")
    fun smallPhoneLandscapeShowsEveryControl() {
        show()
        assertAllControlsFullyVisible()
    }

    @Test
    @Config(qualifiers = "w411dp-h840dp-420dpi")
    fun phonePortraitShowsEveryControl() {
        show()
        assertAllControlsFullyVisible()
    }

    private fun show() = compose.setContent {
        BucketsTheme(dynamicColor = false) {
            ScoreboardScreen(
                state = ScoreboardUiState(
                    isLoading = false,
                    scoreA = 21,
                    scoreB = 18,
                    elapsedSeconds = 754,
                    canUndo = true,
                    lastScorer = LastScorer(Team.A, 3),
                ),
                recentTeamNames = emptyList(),
                snackbarHostState = remember { SnackbarHostState() },
                onScore = { _, _ -> },
                onRename = { _, _ -> },
                onToggleTimer = {},
                onUndo = {},
                onSave = {},
                onNewGame = {},
                onOpenSettings = {},
                onOpenAbout = {},
            )
        }
    }

    private fun assertAllControlsFullyVisible() {
        for (team in listOf("Team A", "Team B")) {
            compose.onNodeWithContentDescription("Add 1 point to $team").assertFullyVisible()
            compose.onNodeWithContentDescription("Add 2 points to $team").assertFullyVisible()
            compose.onNodeWithContentDescription("Add 3 points to $team").assertFullyVisible()
        }
        compose.onNodeWithContentDescription("Start timer, 12:34").assertFullyVisible()
        for (label in listOf("Undo", "Save", "New Game")) {
            compose.onNodeWithText(label).assertFullyVisible()
            compose.onNodeWithText(label, useUnmergedTree = true).assertTextNotClipped()
        }
    }

    private fun SemanticsNodeInteraction.assertTextNotClipped() {
        val results = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        // Width the text needs vs. the width it got.
        assertThat(layout.getLineRight(0) - layout.getLineLeft(0)).isAtMost(layout.size.width + 1f)
        assertThat(layout.hasVisualOverflow).isFalse()
    }

    private fun SemanticsNodeInteraction.assertFullyVisible() {
        assertIsDisplayed()
        val visible = getBoundsInRoot()
        val full = getUnclippedBoundsInRoot()
        assertThat((visible.bottom - visible.top).value).isWithin(0.6f).of((full.bottom - full.top).value)
    }
}
