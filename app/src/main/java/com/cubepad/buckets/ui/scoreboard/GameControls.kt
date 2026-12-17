package com.cubepad.buckets.ui.scoreboard

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cubepad.buckets.R
import com.cubepad.buckets.ui.feedback.FeedbackKind
import com.cubepad.buckets.ui.feedback.LocalFeedback
import com.cubepad.buckets.ui.theme.palette

/** "Game log" card with the most recent basket (RN `showLastScorerSummary`). */
@Composable
fun LastScorerCard(
    lastScorer: LastScorer?,
    modifier: Modifier = Modifier,
    /** A single line, for phones in landscape. */
    compact: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = if (compact) 8.dp else 12.dp)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp),
        ) {
            val accent = lastScorer?.team?.palette
            Box(
                Modifier
                    .size(if (compact) 24.dp else 40.dp)
                    .background(accent?.container ?: MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.SportsBasketball,
                    contentDescription = null,
                    tint = accent?.onContainer ?: MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(if (compact) 16.dp else 24.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                if (!compact) {
                    Text(
                        text = stringResource(R.string.game_log_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val prefix = lastScorer?.let { stringResource(R.string.last_scorer_prefix, it.team.name) }
                val suffix = stringResource(R.string.last_scorer_suffix)
                val noScore = stringResource(R.string.no_score_yet)
                val highlight = accent?.accent ?: MaterialTheme.colorScheme.primary
                val text = remember(lastScorer, prefix, suffix, noScore, highlight) {
                    buildAnnotatedString {
                        if (lastScorer == null || prefix == null) {
                            append(noScore)
                        } else {
                            append(prefix)
                            withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Bold)) { append("+${lastScorer.points}") }
                            append(suffix)
                        }
                    }
                }
                Text(
                    text = text,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    maxLines = if (compact) 1 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Game clock card: large running time, a shape-morphing play/pause toggle, then Undo / Save / New Game. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameClockCard(
    timerLabel: String,
    timerRunning: Boolean,
    canUndo: Boolean,
    onToggleTimer: () -> Unit,
    onUndo: () -> Unit,
    onSave: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalFeedback.current
    val toggleDescription = stringResource(if (timerRunning) R.string.timer_pause else R.string.timer_start, timerLabel)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.game_clock),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = timerLabel,
                        style = MaterialTheme.typography.displaySmallEmphasized,
                        color = if (timerRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                FilledIconToggleButton(
                    checked = timerRunning,
                    onCheckedChange = {
                        feedback.perform(FeedbackKind.Selection)
                        onToggleTimer()
                    },
                    shapes = IconButtonDefaults.toggleableShapes(),
                    modifier = Modifier
                        .size(IconButtonDefaults.largeContainerSize())
                        .semantics { contentDescription = toggleDescription },
                ) {
                    Icon(
                        imageVector = if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        // M3 large icon button icon size.
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            GameActions(canUndo, onUndo, onSave, onNewGame)
        }
    }
}

/**
 * Expressive button group: the pressed button widens. On very narrow windows or huge font scales, items that
 * don't fit move into an overflow menu instead of clipping.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameActions(canUndo: Boolean, onUndo: () -> Unit, onSave: () -> Unit, onNewGame: () -> Unit) {
    val feedback = LocalFeedback.current
    val undoLabel = stringResource(R.string.undo)
    val saveLabel = stringResource(R.string.save)
    val newGameLabel = stringResource(R.string.new_game)
    val undo = {
        feedback.perform(FeedbackKind.Light)
        onUndo()
    }
    val save = {
        feedback.perform(FeedbackKind.Selection)
        onSave()
    }
    val newGame = {
        feedback.perform(FeedbackKind.Medium)
        onNewGame()
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    // Narrow rows (phones, the middle column on tablets): tighter padding and label-only buttons, so full labels fit.
    val narrow = maxWidth < 440.dp
    val padding = when {
        maxWidth < 280.dp -> PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        narrow -> PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        else -> ButtonDefaults.ContentPadding
    }
    // "New Game" is about twice as long as the other labels, so it gets more of a narrow row.
    val newGameWeight = if (narrow) 1.5f else 1f
    val showIcons = !narrow
    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        customItem(
            buttonGroupContent = {
                val interaction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = undo,
                    enabled = canUndo,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = padding,
                    interactionSource = interaction,
                    modifier = Modifier.weight(1f).animateWidth(interaction).heightIn(min = 48.dp),
                ) { ButtonContent(Icons.AutoMirrored.Filled.Undo.takeIf { showIcons }, undoLabel) }
            },
            menuContent = { state ->
                MenuItem(undoLabel, Icons.AutoMirrored.Filled.Undo, enabled = canUndo) {
                    state.dismiss()
                    undo()
                }
            },
        )
        customItem(
            buttonGroupContent = {
                val interaction = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = save,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = padding,
                    interactionSource = interaction,
                    modifier = Modifier.weight(1f).animateWidth(interaction).heightIn(min = 48.dp),
                ) { ButtonContent(Icons.Filled.Save.takeIf { showIcons }, saveLabel) }
            },
            menuContent = { state ->
                MenuItem(saveLabel, Icons.Filled.Save) {
                    state.dismiss()
                    save()
                }
            },
        )
        customItem(
            buttonGroupContent = {
                val interaction = remember { MutableInteractionSource() }
                Button(
                    onClick = newGame,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = padding,
                    interactionSource = interaction,
                    modifier = Modifier.weight(newGameWeight).animateWidth(interaction).heightIn(min = 48.dp),
                ) { ButtonContent(Icons.Filled.Refresh.takeIf { showIcons }, newGameLabel) }
            },
            menuContent = { state ->
                MenuItem(newGameLabel, Icons.Filled.Refresh) {
                    state.dismiss()
                    newGame()
                }
            },
        )
    }
    }
}

@Composable
private fun ButtonContent(icon: ImageVector?, label: String) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    }
    Text(
        text = label,
        maxLines = 1,
        softWrap = false,
        // Shrinks a little instead of clipping on the narrowest phones.
        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = LocalTextStyle.current.fontSize),
    )
}

@Composable
private fun MenuItem(label: String, icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        enabled = enabled,
        leadingIcon = { Icon(icon, contentDescription = null) },
    )
}
