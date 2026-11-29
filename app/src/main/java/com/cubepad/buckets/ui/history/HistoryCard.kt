package com.cubepad.buckets.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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
import com.cubepad.buckets.ui.components.pressScale
import com.cubepad.buckets.ui.share.rememberResultSharer
import com.cubepad.buckets.ui.theme.palette
import kotlinx.coroutines.launch

/**
 * One saved game as a scoreline inside a date group: a row per team (colour marker, name, score; the winner is
 * emphasised in its team colour with a trophy), then duration and category. Tap opens the game log; the overflow
 * menu moves the game to another category or deletes it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryCard(
    game: SavedGame,
    categories: List<GameCategory>,
    shape: Shape,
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
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction, pressed = 0.98f)
    Surface(
        onClick = onOpenLog,
        interactionSource = interaction,
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = description },
    ) {
        Row(Modifier.padding(start = 20.dp, end = 4.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TeamLine(Team.A, game.teamAName, game.scoreA, isWinner = game.winner == Team.A)
                TeamLine(Team.B, game.teamBName, game.scoreB, isWinner = game.winner == Team.B)
                Row(
                    Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MetaIconText(Icons.Outlined.Timer, game.duration)
                    Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.outline, CircleShape))
                    MetaIconText(Icons.Outlined.Sell, game.categoryName)
                }
            }
            GameMenu(game, categories, onChangeCategory, onDelete)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TeamLine(team: Team, name: String, score: Int, isWinner: Boolean) {
    val palette = team.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(4.dp)
                .height(22.dp)
                .background(palette.mark.copy(alpha = if (isWinner) 1f else 0.45f), CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = if (isWinner) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                color = if (isWinner) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (isWinner) {
                Icon(
                    Icons.Outlined.EmojiEvents,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.padding(start = 6.dp).size(18.dp),
                )
            }
        }
        Text(
            text = score.toString(),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            color = if (isWinner) palette.accent else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.padding(start = 12.dp, end = 8.dp).widthIn(min = 56.dp),
        )
    }
}

@Composable
private fun MetaIconText(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Overflow menu: share the result, move to another category (current one checked) or delete. */
@Composable
private fun GameMenu(
    game: SavedGame,
    categories: List<GameCategory>,
    onChangeCategory: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val share = rememberResultSharer()
    Box {
        TooltipIconButton(
            Icons.Filled.MoreVert,
            stringResource(R.string.more_options_for, "${game.teamAName} vs ${game.teamBName}"),
            onClick = { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share_result)) },
                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                onClick = {
                    open = false
                    share(game)
                },
            )
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text(
                stringResource(R.string.move_to_category),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            categories.forEach { category ->
                val current = category.id == game.categoryId
                DropdownMenuItem(
                    text = { Text(category.name) },
                    leadingIcon = {
                        if (current) Icon(Icons.Filled.Check, contentDescription = null) else Spacer(Modifier.size(24.dp))
                    },
                    onClick = {
                        open = false
                        if (!current) onChangeCategory(category.id)
                    },
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete_game), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}

/** Bottom sheet with the score log (phones). */
@OptIn(ExperimentalMaterial3Api::class)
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
 * One game's details: stats (score flow chart, largest leads), then the score log, newest first, with Team A on the
 * start side and Team B on the end side. A share button sits in the header. Shown in a bottom sheet on phones and in
 * the detail pane next to the list on wide windows ([onClose] null = no Close button).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameLogContent(game: SavedGame, onClose: (() -> Unit)?, modifier: Modifier = Modifier) {
    val share = rememberResultSharer()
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
            TooltipIconButton(Icons.Outlined.Share, stringResource(R.string.share_result), onClick = { share(game) })
            if (onClose != null) {
                TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
            }
        }
        val events = remember(game.scoreLog) { game.scoreLog.asReversed() }
        LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)) {
            item(key = "stats") { GameStatsCard(game) }
            item(key = "headers") {
                Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp)) {
                    TeamHeader(game.teamAName, Team.A, Modifier.weight(1f))
                    Box(Modifier.width(72.dp))
                    TeamHeader(game.teamBName, Team.B, Modifier.weight(1f))
                }
            }
            if (events.isEmpty()) {
                item(key = "empty") { EmptyState(Icons.Outlined.Timeline, stringResource(R.string.no_score_events)) }
            }
            // Event ids are not unique across repeated saves (B6), so key by position.
            itemsIndexed(events) { _, event ->
                LogRow(event, if (event.team == Team.A) game.teamAName else game.teamBName)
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
