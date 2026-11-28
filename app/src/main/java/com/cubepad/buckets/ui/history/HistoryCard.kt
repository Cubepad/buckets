package com.cubepad.buckets.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cubepad.buckets.R
import com.cubepad.buckets.game.DurationFormat
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.ScoreEvent
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.components.EmptyState
import com.cubepad.buckets.ui.components.TooltipIconButton
import com.cubepad.buckets.ui.theme.palette
import kotlinx.coroutines.launch

/**
 * One saved game. Header (date + duration, delete), one result row per team with the winner emphasized in
 * its team color, and the category chip. Tap the card for the game log.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryCard(
    game: SavedGame,
    categories: List<GameCategory>,
    onOpenLog: () -> Unit,
    onChangeCategory: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val description = stringResource(
        R.string.history_card_description,
        game.dateLabel,
        game.teamAName,
        game.scoreA,
        game.teamBName,
        game.scoreB,
        game.duration,
        game.categoryName,
    )
    Card(
        onClick = onOpenLog,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(top = 8.dp)) {
                    Text(game.dateLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Outlined.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            stringResource(R.string.duration_label, game.duration),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TooltipIconButton(Icons.Outlined.Delete, stringResource(R.string.delete_game), onDelete)
            }
            Column(Modifier.padding(end = 12.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TeamResultRow(Team.A, game.teamAName, game.scoreA, isWinner = game.winner == Team.A)
                TeamResultRow(Team.B, game.teamBName, game.scoreB, isWinner = game.winner == Team.B)
            }
            CategoryChip(game.categoryName, categories, onChangeCategory, Modifier.padding(top = 8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TeamResultRow(team: Team, name: String, score: Int, isWinner: Boolean) {
    val palette = team.palette
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(40.dp)
                .background(if (isWinner) palette.container else MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Shield,
                contentDescription = null,
                tint = if (isWinner) palette.onContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = name,
            style = if (isWinner) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = score.toString(),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            color = if (isWinner) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryChip(
    categoryName: String,
    categories: List<GameCategory>,
    onChangeCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val description = stringResource(R.string.change_category, categoryName)
    Box(modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(categoryName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Outlined.Sell, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
            modifier = Modifier.semantics { contentDescription = description },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.name) },
                    onClick = {
                        expanded = false
                        onChangeCategory(category.id)
                    },
                )
            }
        }
    }
}

/** Bottom sheet with the score log, newest first: Team A on the start side, Team B on the end side. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameLogSheet(game: SavedGame, onDismiss: () -> Unit) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        GameLogContent(
            game = game,
            onClose = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
        )
    }
}

/**
 * Score log of one game, newest first: Team A on the start side, Team B on the end side. Shown in a bottom sheet on
 * phones and in the detail pane next to the list on wide windows ([onClose] null = no Close button).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameLogContent(game: SavedGame, onClose: (() -> Unit)?, modifier: Modifier = Modifier) {
    run {
        Column(modifier.padding(horizontal = 24.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.game_log_title), style = MaterialTheme.typography.headlineSmallEmphasized)
                    Text(
                        text = stringResource(R.string.game_log_subtitle, game.teamAName, game.teamBName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onClose != null) {
                    TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp)) {
                TeamHeader(game.teamAName, Team.A, Modifier.weight(1f))
                Box(Modifier.width(72.dp))
                TeamHeader(game.teamBName, Team.B, Modifier.weight(1f))
            }
            if (game.scoreLog.isEmpty()) {
                EmptyState(Icons.Outlined.Timeline, stringResource(R.string.no_score_events))
            } else {
                val events = remember(game.scoreLog) { game.scoreLog.asReversed() }
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    // Event ids are not unique across repeated saves (B6), so key by position.
                    itemsIndexed(events) { _, event ->
                        LogRow(event, if (event.team == Team.A) game.teamAName else game.teamBName)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamHeader(name: String, team: Team, modifier: Modifier) {
    Text(
        text = name,
        style = MaterialTheme.typography.titleSmall,
        color = team.palette.accent,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun LogRow(event: ScoreEvent, teamName: String) {
    val time = DurationFormat.formatOrZero(event.elapsedSeconds)
    val description = stringResource(R.string.log_entry_description, teamName, event.points, time)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (event.team == Team.A) PointsChip(event.points, Team.A.palette.container, Team.A.palette.onContainer)
        }
        Text(
            text = time,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(72.dp),
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (event.team == Team.B) PointsChip(event.points, Team.B.palette.container, Team.B.palette.onContainer)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PointsChip(points: Int, container: Color, content: Color) {
    Surface(shape = MaterialTheme.shapes.large, color = container, contentColor = content) {
        Text(
            text = "+$points",
            style = MaterialTheme.typography.labelLargeEmphasized,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(64.dp).padding(vertical = 8.dp),
        )
    }
}
