package com.cubepad.buckets.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
import com.cubepad.buckets.ui.components.BucketsTopAppBar
import com.cubepad.buckets.ui.components.ConfirmDialog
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    Scaffold(topBar = { BucketsTopAppBar(title = stringResource(R.string.history_title)) }) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { ContainedLoadingIndicator() }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.showCategoryFilters) {
                    item(key = "filters") {
                        CategoryFilters(state.categories, state.selectedCategoryId, onSelectCategory)
                    }
                }
                item(key = "clear") {
                    Button(
                        onClick = { if (state.confirmDestructiveActions) confirmClear = true else onClearAll() },
                        enabled = state.hasAnyGames,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.clear_all_history)) }
                }
                if (state.games.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.no_games),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        )
                    }
                }
                items(state.games, key = { it.id }) { game ->
                    HistoryCard(
                        game = game,
                        categories = state.categories,
                        onOpenLog = { openLogId = game.id },
                        onChangeCategory = { onChangeCategory(game.id, it) },
                        onDelete = { if (state.confirmDestructiveActions) confirmDeleteId = game.id else onDeleteGame(game.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    openLogId?.let { id ->
        val game = state.games.firstOrNull { it.id == id }
        if (game == null) openLogId = null else GameLogSheet(game, onDismiss = { openLogId = null })
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.clear_history_title),
            text = stringResource(R.string.clear_history_text),
            confirmLabel = stringResource(R.string.clear),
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
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.filter_categories),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") { Filter(stringResource(R.string.filter_all), selectedId == null) { onSelect(null) } }
                items(categories, key = { it.id }) { category ->
                    Filter(category.name, selectedId == category.id) { onSelect(category.id) }
                }
            }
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
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(0.dp).heightIn(max = FilterChipDefaults.IconSize)) }
        } else {
            null
        },
    )
}

// region Previews

internal val previewGames = listOf(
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
        teamBName = "Team B",
        scoreA = 11,
        scoreB = 11,
        categoryId = "duel",
        categoryName = "1v1 Battles",
        scoreLog = emptyList(),
    ),
)

@PreviewLightDark
@Composable
private fun HistoryPreview() {
    BucketsTheme(dynamicColor = false) {
        HistoryScreen(
            state = HistoryUiState(
                isLoading = false,
                games = previewGames,
                hasAnyGames = true,
                categories = DefaultCategories.all,
            ),
            onSelectCategory = {},
            onClearAll = {},
            onDeleteGame = {},
            onChangeCategory = { _, _ -> },
        )
    }
}

@PreviewLightDark
@Composable
private fun HistoryEmptyPreview() {
    BucketsTheme(dynamicColor = false) {
        HistoryScreen(
            state = HistoryUiState(isLoading = false, categories = DefaultCategories.all),
            onSelectCategory = {},
            onClearAll = {},
            onDeleteGame = {},
            onChangeCategory = { _, _ -> },
        )
    }
}

// endregion
