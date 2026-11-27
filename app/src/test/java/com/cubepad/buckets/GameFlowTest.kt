package com.cubepad.buckets

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Main game flow through the real UI (Robolectric, no device needed):
 * start a game → score → save ("finish") → the game appears in History.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class GameFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
        compose.waitUntilAtLeastOneExists(hasText("Buckets Scoreboard"), timeoutMillis = 10_000)
        compose.waitUntilAtLeastOneExists(hasContentDescription("Add 2 points to Team A"), timeoutMillis = 10_000)
    }

    @Test
    fun startScoreSaveAndSeeItInHistory() {
        // New game starts at 0-0.
        compose.onNodeWithContentDescription("Team A 0, Team B 0").assertExists()

        // Score: A +2, B +3, A +1.
        compose.onNodeWithContentDescription("Add 2 points to Team A").performClick()
        compose.onNodeWithContentDescription("Add 3 points to Team B").performClick()
        compose.onNodeWithContentDescription("Add 1 point to Team A").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("Team A 3, Team B 3"))

        // Undo the last basket.
        compose.onNodeWithText("Undo").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("Team A 2, Team B 3"))

        // Finish: save to history.
        compose.onNodeWithText("Save").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Game saved to history"), timeoutMillis = 10_000)

        // The game is listed in History.
        compose.onNodeWithText("History").performClick()
        compose.waitUntilAtLeastOneExists(hasText("2 — 3"), timeoutMillis = 10_000)
        compose.onAllNodesWithText("Pickup Games").onFirst().assertExists()
    }

    @Test
    fun newGameAsksForConfirmationAndResets() {
        compose.onNodeWithContentDescription("Add 3 points to Team A").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("Team A 3, Team B 0"))

        compose.onNodeWithText("New Game").performClick()
        compose.onNodeWithText("Confirm New Game").assertExists()
        compose.onNodeWithText("Yes").performClick()

        compose.waitUntilAtLeastOneExists(hasContentDescription("Team A 0, Team B 0"))
    }
}
