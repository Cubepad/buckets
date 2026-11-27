package com.cubepad.buckets.ui.scoreboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.R
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.components.BucketsTopAppBar
import com.cubepad.buckets.ui.components.ConfirmDialog
import com.cubepad.buckets.ui.components.KeepScreenOn
import com.cubepad.buckets.ui.components.LimitedTextField
import com.cubepad.buckets.ui.theme.BucketsTheme

@Composable
fun ScoreboardRoute(
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: ScoreboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.game_saved)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ScoreboardEvent.GameSaved -> snackbarHostState.showSnackbar(savedMessage)
            }
        }
    }
    // Keep the display awake while the game clock is running.
    KeepScreenOn(enabled = state.timerRunning)

    ScoreboardScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onScore = viewModel::score,
        onRename = viewModel::rename,
        onToggleTimer = viewModel::toggleTimer,
        onUndo = viewModel::undo,
        onSave = viewModel::save,
        onNewGame = viewModel::newGame,
        onOpenSettings = onOpenSettings,
        onOpenAbout = onOpenAbout,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScoreboardScreen(
    state: ScoreboardUiState,
    snackbarHostState: SnackbarHostState,
    onScore: (Team, Int) -> Unit,
    onRename: (Team, String) -> Unit,
    onToggleTimer: () -> Unit,
    onUndo: () -> Unit,
    onSave: () -> Unit,
    onNewGame: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    var renaming by rememberSaveable { mutableStateOf<Team?>(null) }
    var confirmNewGame by rememberSaveable { mutableStateOf(false) }
    val requestNewGame = { if (state.confirmDestructiveActions) confirmNewGame = true else onNewGame() }

    Scaffold(
        topBar = {
            BucketsTopAppBar(
                title = stringResource(R.string.scoreboard_title),
                actions = { OverflowMenu(onOpenSettings, onOpenAbout) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (state.isLoading) {
            val loading = stringResource(R.string.loading)
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator(Modifier.semantics { contentDescription = loading })
            }
            return@Scaffold
        }
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            val wide = maxWidth > maxHeight && maxWidth >= 600.dp
            val controls: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.showLastScorerSummary) LastScorerSummary(state.lastScorer)
                    GameControls(
                        timerLabel = state.timerLabel,
                        timerRunning = state.timerRunning,
                        canUndo = state.canUndo,
                        onToggleTimer = onToggleTimer,
                        onUndo = onUndo,
                        onSave = onSave,
                        onNewGame = requestNewGame,
                    )
                }
            }
            if (wide) {
                // Landscape / large screens: score on the start side, buttons and controls on the end side.
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ScoreCardContainer(
                        state.scoreA,
                        state.scoreB,
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    ) {
                        ScoreHeader(state, onRenameRequest = { renaming = it })
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ScoreButtonGrid(state.teamAName, state.teamBName, onScore)
                        controls(Modifier)
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(PaddingValues(12.dp, 4.dp, 12.dp, 16.dp)),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ScoreCardContainer(state.scoreA, state.scoreB) {
                            ScoreHeader(state, onRenameRequest = { renaming = it })
                            ScoreButtonGrid(state.teamAName, state.teamBName, onScore, Modifier.padding(top = 8.dp))
                        }
                        controls(Modifier)
                    }
                }
            }
        }
    }

    renaming?.let { team ->
        RenameTeamDialog(
            team = team,
            currentName = state.teamName(team),
            onConfirm = { name ->
                onRename(team, name)
                renaming = null
            },
            onDismiss = { renaming = null },
        )
    }
    if (confirmNewGame) {
        ConfirmDialog(
            title = stringResource(R.string.new_game_confirm_title),
            text = stringResource(R.string.new_game_confirm_text),
            confirmLabel = stringResource(R.string.yes),
            onConfirm = {
                confirmNewGame = false
                onNewGame()
            },
            onDismiss = { confirmNewGame = false },
        )
    }
}

@Composable
private fun OverflowMenu(onOpenSettings: () -> Unit, onOpenAbout: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = !expanded }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.menu_more))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_settings)) },
                leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenSettings()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_about)) },
                leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenAbout()
                },
            )
        }
    }
}

@Composable
private fun RenameTeamDialog(
    team: Team,
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by rememberSaveable(team) { mutableStateOf(currentName) }
    val label = stringResource(if (team == Team.A) R.string.team_a else R.string.team_b)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_team_title, label)) },
        text = {
            LimitedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = stringResource(R.string.rename_team_label, label),
                maxLength = GameRules.MAX_TEAM_NAME_LENGTH,
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(draft) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// region Previews

private val previewState = ScoreboardUiState(
    isLoading = false,
    teamAName = "Lakers",
    teamBName = "Team B",
    scoreA = 21,
    scoreB = 18,
    elapsedSeconds = 754,
    timerRunning = true,
    canUndo = true,
    lastScorer = LastScorer(Team.A, 3),
)

@Composable
private fun ScoreboardPreviewContent(state: ScoreboardUiState) {
    BucketsTheme(dynamicColor = false) {
        ScoreboardScreen(
            state = state,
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

@PreviewLightDark
@Composable
private fun ScoreboardPreview() = ScoreboardPreviewContent(previewState)

@PreviewLightDark
@Composable
private fun ScoreboardNewGamePreview() = ScoreboardPreviewContent(ScoreboardUiState(isLoading = false))

@Preview(name = "Landscape", widthDp = 840, heightDp = 400)
@Composable
private fun ScoreboardLandscapePreview() = ScoreboardPreviewContent(previewState)

@Preview(name = "Font 200%", fontScale = 2f)
@Composable
private fun ScoreboardLargeFontPreview() = ScoreboardPreviewContent(previewState)

// endregion
