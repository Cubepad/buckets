package com.cubepad.buckets.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.cubepad.buckets.ui.adaptive.WidthClass
import com.cubepad.buckets.ui.adaptive.rememberWindowWidthClass
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.R
import com.cubepad.buckets.game.DefaultCategories
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.ScoreEvent
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.components.BucketsFlexibleTopAppBar
import com.cubepad.buckets.ui.components.ConfirmDialog
import com.cubepad.buckets.ui.components.EmptyState
import com.cubepad.buckets.ui.components.TooltipIconButton
import com.cubepad.buckets.ui.components.rememberCollapsingScrollBehavior
import com.cubepad.buckets.ui.theme.BucketsTheme

@Composable
fun HistoryRoute(viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(
        state = state,
        onSelectCategory = viewModel::selectCategory,
        onClearAll = viewModel::clearAll,
        onDeleteGame = viewModel::deleteGame,
        onChangeCategory = viewModel::changeCategory,
    )
}

/** Saved games in an adaptive grid: one column on phones, two or more on tablets and desktop windows. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onSelectCategory: (String?) -> Unit,
    onClearAll: () -> Unit,
    onDeleteGame: (String) -> Unit,
    onChangeCategory: (gameId: String, categoryId: String) -> Unit,
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var confirmDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var openLogId by rememberSaveable { mutableStateOf<String?>(null) }
    // Expanded windows and wider: room for the grid plus a 400dp log pane next to the rail.
    val twoPane = rememberWindowWidthClass() >= WidthClass.Expanded
    val scrollBehavior = rememberCollapsingScrollBehavior()
    val gridState = rememberLazyGridState()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BucketsFlexibleTopAppBar(
                title = stringResource(R.string.history_title),
                subtitle = if (state.isLoading) null else pluralStringResource(R.plurals.history_subtitle, state.games.size, state.games.size),
                scrollBehavior = scrollBehavior,
                actions = {
                    TooltipIconButton(
                        icon = Icons.Outlined.DeleteSweep,
                        label = stringResource(R.string.clear_all_history),
                        enabled = state.hasAnyGames,
                        onClick = { if (state.confirmDestructiveActions) confirmClear = true else onClearAll() },
                    )
                },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { ContainedLoadingIndicator() }
            return@Scaffold
        }
        // List-detail on wide windows: games on the start side, the selected game's log in a pane on the end side.
        Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    state = gridState,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 24.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.showCategoryFilters) {
                        item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                            CategoryFilters(state.categories, state.selectedCategoryId, onSelectCategory)
                        }
                    }
                    if (state.games.isEmpty()) {
                        item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                            EmptyState(Icons.Outlined.History, stringResource(R.string.no_games))
                        }
                    }
                    items(state.games, key = { it.id }) { game ->
                        HistoryCard(
                            game = game,
                            categories = state.categories,
                            onOpenLog = { openLogId = game.id },
                            onChangeCategory = { onChangeCategory(game.id, it) },
                            onDelete = { if (state.confirmDestructiveActions) confirmDeleteId = game.id else onDeleteGame(game.id) },
                            selected = twoPane && game.id == openLogId,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                if (twoPane) {
                    Surface(
                        modifier = Modifier
                            .width(400.dp)
                            .fillMaxHeight()
                            .padding(top = padding.calculateTopPadding() + 8.dp, end = 16.dp, bottom = 16.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        val selectedGame = state.games.firstOrNull { it.id == openLogId }
                        if (selectedGame == null) {
                            Box(contentAlignment = Alignment.Center) {
                                EmptyState(Icons.Outlined.Timeline, stringResource(R.string.select_game_hint))
                            }
                        } else {
                            GameLogContent(selectedGame, onClose = null, modifier = Modifier.padding(top = 16.dp))
                        }
                    }
                }
            }
        }
    }

    if (!twoPane) {
        openLogId?.let { id ->
            val game = state.games.firstOrNull { it.id == id }
            if (game == null) openLogId = null else GameLogSheet(game, onDismiss = { openLogId = null })
        }
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.clear_history_title),
            text = stringResource(R.string.clear_history_text),
            confirmLabel = stringResource(R.string.clear),
            icon = Icons.Outlined.DeleteSweep,
            onConfirm = {
                confirmClear = false
                onClearAll()
            },
            onDismiss = { confirmClear = false },
        )
    }
    confirmDeleteId?.let { id ->
        val game = state.games.firstOrNull { it.id == id }
        if (game == null) {
            confirmDeleteId = null
        } else {
            ConfirmDialog(
                title = stringResource(R.string.delete_game_title),
                text = stringResource(R.string.delete_game_text, game.teamAName, game.teamBName),
                confirmLabel = stringResource(R.string.delete),
                icon = Icons.Outlined.DeleteForever,
                onConfirm = {
                    confirmDeleteId = null
                    onDeleteGame(id)
                },
                onDismiss = { confirmDeleteId = null },
            )
        }
    }
}

@Composable
private fun CategoryFilters(
    categories: List<GameCategory>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
) {
    val label = stringResource(R.string.filter_categories)
    LazyRow(
        modifier = Modifier.semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all") { Filter(stringResource(R.string.filter_all), selectedId == null) { onSelect(null) } }
        items(categories, key = { it.id }) { category ->
            Filter(category.name, selectedId == category.id) { onSelect(category.id) }
        }
    }
}

@Composable
private fun Filter(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
        } else {
            null
        },
    )
}

// region Previews

private val previewGames = listOf(
    SavedGame(
        id = "1795795200000-a1b2c3d4e5f6a",
        createdAtEpochMs = 1_795_795_200_000,
        dateLabel = "Nov 27, 2026",
        duration = "12:34",
        teamAName = "Lakers",
        teamBName = "Team B",
        scoreA = 21,
        scoreB = 18,
        categoryId = "pickup",
        categoryName = "Pickup Games",
        scoreLog = listOf(
            ScoreEvent("e1", Team.A, 2, "2026-11-27T15:48:20.000Z", 0),
            ScoreEvent("e2", Team.B, 3, "2026-11-27T15:49:02.000Z", 42),
        ),
    ),
    SavedGame(
        id = "1795708800000-0f1e2d3c4b5a6",
        createdAtEpochMs = 1_795_708_800_000,
        dateLabel = "Nov 26, 2026",
        duration = "08:00",
        teamAName = "Team A",
        teamBName = "Celtics",
        scoreA = 9,
        scoreB = 11,
        categoryId = "duel",
        categoryName = "1v1 Battles",
        scoreLog = emptyList(),
    ),
)

@Composable
private fun HistoryPreviewContent(state: HistoryUiState) = BucketsTheme(dynamicColor = false) {
    HistoryScreen(state = state, onSelectCategory = {}, onClearAll = {}, onDeleteGame = {}, onChangeCategory = { _, _ -> })
}

@PreviewLightDark
@Composable
private fun HistoryPreview() = HistoryPreviewContent(
    HistoryUiState(isLoading = false, games = previewGames, hasAnyGames = true, categories = DefaultCategories.all),
)

@Preview(name = "Tablet", device = Devices.TABLET)
@Composable
private fun HistoryTabletPreview() = HistoryPreviewContent(
    HistoryUiState(isLoading = false, games = previewGames + previewGames.map { it.copy(id = it.id + "x") }, hasAnyGames = true, categories = DefaultCategories.all),
)

@PreviewLightDark
@Composable
private fun HistoryEmptyPreview() = HistoryPreviewContent(HistoryUiState(isLoading = false, categories = DefaultCategories.all))

// endregion
