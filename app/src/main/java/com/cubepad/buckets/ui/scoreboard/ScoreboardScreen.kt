package com.cubepad.buckets.ui.scoreboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import com.cubepad.buckets.ui.feedback.FeedbackKind
import com.cubepad.buckets.ui.feedback.LocalFeedback
import com.cubepad.buckets.ui.share.rememberResultSharer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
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
import com.cubepad.buckets.ui.components.TooltipIconButton
import com.cubepad.buckets.ui.theme.BucketsTheme

@Composable
fun ScoreboardRoute(
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: ScoreboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val recentTeamNames by viewModel.recentTeamNames.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.game_saved)
    val shareLabel = stringResource(R.string.share)
    val share = rememberResultSharer()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ScoreboardEvent.GameSaved -> {
                    val result = snackbarHostState.showSnackbar(
                        message = savedMessage,
                        actionLabel = shareLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) share(event.game)
                }
            }
        }
    }
    // Keep the display awake while the game clock is running.
    KeepScreenOn(enabled = state.timerRunning)

    ScoreboardScreen(
        state = state,
        recentTeamNames = recentTeamNames,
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

/**
 * Three layouts from the same pieces:
 * - Compact / portrait: both team panels side by side, then the lead bar, game log and game clock.
 * - Landscape and large windows: Team A | game clock, lead bar, game log | Team B. Short windows (phones in landscape)
 *   get a compact version with the score buttons in a row.
 * - Tall tablets: the portrait layout, width-limited and centred.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScoreboardScreen(
    state: ScoreboardUiState,
    recentTeamNames: List<String>,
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
                actions = {
                    TooltipIconButton(Icons.Outlined.Settings, stringResource(R.string.menu_settings), onOpenSettings)
                    OverflowMenu(onOpenAbout)
                },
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

        val panel: @Composable (Team, Modifier, Dp, Boolean, Boolean) -> Unit = { team, modifier, buttonHeight, spread, buttonsInRow ->
            TeamPanel(
                team = team,
                name = state.teamName(team),
                score = if (team == Team.A) state.scoreA else state.scoreB,
                showEditHint = state.showEditHints,
                onRename = { renaming = team },
                onScore = { points -> onScore(team, points) },
                pointValues = state.pointValues,
                buttonHeight = buttonHeight,
                spreadContent = spread,
                buttonsInRow = buttonsInRow,
                modifier = modifier,
            )
        }
        // A full-height team panel that still scrolls if the window is too short for its content.
        val fullHeightPanel: @Composable (Team, Modifier, Dp, Boolean) -> Unit = { team, modifier, buttonHeight, buttonsInRow ->
            BoxWithConstraints(modifier.fillMaxHeight()) {
                val height = maxHeight
                panel(team, Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = height), buttonHeight, true, buttonsInRow)
            }
        }
        val details: @Composable (showLastScorer: Boolean, compact: Boolean) -> Unit = { showLastScorer, compact ->
            if (state.showScoreProgress) {
                LeadIndicator(
                    scoreA = state.scoreA,
                    scoreB = state.scoreB,
                    leaderName = state.leader?.let(state::teamName),
                    leader = state.leader,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            if (showLastScorer) LastScorerCard(state.lastScorer, compact = compact)
            GameClockCard(
                timerLabel = state.timerLabel,
                timerRunning = state.timerRunning,
                canUndo = state.canUndo,
                onToggleTimer = onToggleTimer,
                onUndo = onUndo,
                onSave = onSave,
                onNewGame = requestNewGame,
            )
        }

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            val sideBySide = maxWidth >= 600.dp && maxWidth > maxHeight
            val wideEnoughForLargeButtons = maxWidth >= 600.dp
            if (sideBySide) {
                // Short landscape phones get compact buttons; tall tablets in landscape get large ones.
                val buttonHeight = when {
                    maxHeight < 480.dp -> ButtonDefaults.MinHeight
                    maxHeight >= 600.dp -> ButtonDefaults.LargeContainerHeight
                    else -> ButtonDefaults.MediumContainerHeight
                }
                // Phones in landscape are too short for stacked score buttons: put them in a row and tighten the middle
                // column, so every control is on screen without scrolling.
                val compact = maxHeight < stackedPanelHeight(state.pointValues.size) + 16.dp
                val bottomPadding = 8.dp
                val topPadding = if (compact) 0.dp else 8.dp
                val gap = if (compact) 8.dp else 16.dp
                // On the shortest windows the last-scorer line gives way to the clock and its buttons.
                val middleHeight = ClockCardHeight + CompactLastScorerHeight + gap +
                    (if (state.showScoreProgress) LeadIndicatorHeight + gap else 0.dp)
                val roomForLastScorer = !compact || maxHeight - topPadding - bottomPadding >= middleHeight
                Row(
                    Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    fullHeightPanel(Team.A, Modifier.weight(1f), buttonHeight, compact)
                    Column(
                        Modifier.weight(1.3f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                    ) { details(state.showLastScorerSummary && roomForLastScorer, compact) }
                    fullHeightPanel(Team.B, Modifier.weight(1f), buttonHeight, compact)
                }
            } else {
                // Portrait: everything fits on one screen. The details (lead bar, game log, clock card) are measured
                // and the team panels take exactly the remaining height, spreading their content. If the window is too
                // short (small phones, 200% font) the panels fall back to their natural size and the page scrolls.
                val density = LocalDensity.current
                var detailsHeightPx by remember { mutableIntStateOf(0) }
                val detailsHeight = with(density) { detailsHeightPx.toDp() }
                val gap = 12.dp
                val topPadding = 8.dp
                val bottomPadding = 16.dp
                val panelMinHeight = (maxHeight - topPadding - bottomPadding - gap - detailsHeight).coerceAtLeast(0.dp)
                // Phones: 48dp buttons so the whole scoreboard fits; tablets in portrait: large buttons.
                val buttonHeight = if (wideEnoughForLargeButtons) ButtonDefaults.LargeContainerHeight else 48.dp
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        // No intrinsic height here: the auto-sizing score text under-reports its intrinsic height,
                        // which clipped the +3 buttons. A shared min height keeps both panels the same size.
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                            verticalAlignment = Alignment.Top,
                        ) {
                            panel(Team.A, Modifier.weight(1f).heightIn(min = panelMinHeight), buttonHeight, true, false)
                            panel(Team.B, Modifier.weight(1f).heightIn(min = panelMinHeight), buttonHeight, true, false)
                        }
                        Column(
                            Modifier.onSizeChanged { detailsHeightPx = it.height },
                            verticalArrangement = Arrangement.spacedBy(gap),
                        ) { details(state.showLastScorerSummary, false) }
                    }
                }
            }
        }
    }

    renaming?.let { team ->
        RenameTeamDialog(
            team = team,
            currentName = state.teamName(team),
            // Don't offer the names already on the scoreboard (either team).
            suggestions = recentTeamNames.filter { name ->
                !name.equals(state.teamAName, ignoreCase = true) && !name.equals(state.teamBName, ignoreCase = true)
            },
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
            icon = Icons.Outlined.RestartAlt,
            onConfirm = {
                confirmNewGame = false
                onNewGame()
            },
            onDismiss = { confirmNewGame = false },
        )
    }
}

/** Height of a team panel with [buttons] stacked score buttons: padding, name, score and 48dp touch targets. */
private fun stackedPanelHeight(buttons: Int): Dp = 24.dp + 48.dp + 112.dp + 48.dp * buttons + 8.dp * (buttons - 1)

// Heights of the middle column's parts at the default font size (with larger fonts the column scrolls).
private val LeadIndicatorHeight = 36.dp
private val CompactLastScorerHeight = 40.dp
private val ClockCardHeight = 192.dp

@Composable
private fun OverflowMenu(onOpenAbout: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TooltipIconButton(Icons.Filled.MoreVert, stringResource(R.string.menu_more), onClick = { expanded = !expanded })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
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

/**
 * Rename a team: type a name, or tap one of the recent team names (from saved games) to use it straight away.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RenameTeamDialog(
    team: Team,
    currentName: String,
    suggestions: List<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by rememberSaveable(team) { mutableStateOf(currentName) }
    val label = stringResource(if (team == Team.A) R.string.team_a else R.string.team_b)
    val feedback = LocalFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_team_title, label)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LimitedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = stringResource(R.string.rename_team_label, label),
                    maxLength = GameRules.MAX_TEAM_NAME_LENGTH,
                )
                if (suggestions.isNotEmpty()) {
                    Text(
                        stringResource(R.string.recent_teams),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { heading() },
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        suggestions.forEach { name ->
                            val useLabel = stringResource(R.string.use_team_name, name)
                            SuggestionChip(
                                onClick = {
                                    feedback.perform(FeedbackKind.Selection)
                                    onConfirm(name)
                                },
                                label = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                icon = { Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(SuggestionChipDefaults.IconSize)) },
                                modifier = Modifier.semantics { contentDescription = useLabel },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(draft) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// region Previews

private val previewState = ScoreboardUiState(
    isLoading = false,
    teamAName = "Riverside",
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
            recentTeamNames = listOf("Hilltop", "Downtown", "Eastside"),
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

@Preview(name = "Phone landscape", widthDp = 840, heightDp = 400)
@Composable
private fun ScoreboardLandscapePreview() = ScoreboardPreviewContent(previewState)

@Preview(name = "Tablet", device = Devices.TABLET)
@Composable
private fun ScoreboardTabletPreview() = ScoreboardPreviewContent(previewState)

@Preview(name = "Font 200%", fontScale = 2f)
@Composable
private fun ScoreboardLargeFontPreview() = ScoreboardPreviewContent(previewState)

// endregion
