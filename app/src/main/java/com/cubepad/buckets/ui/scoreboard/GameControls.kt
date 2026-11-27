package com.cubepad.buckets.ui.scoreboard

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cubepad.buckets.R
import com.cubepad.buckets.ui.feedback.FeedbackKind
import com.cubepad.buckets.ui.feedback.LocalFeedback

/** "Game Log:" card with the last scorer (RN `showLastScorerSummary`). */
@Composable
fun LastScorerSummary(lastScorer: LastScorer?, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.game_log_label),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 8.dp),
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val prefix = lastScorer?.let { stringResource(R.string.last_scorer_prefix, it.team.name) }
            val suffix = stringResource(R.string.last_scorer_suffix)
            val noScore = stringResource(R.string.no_score_yet)
            val primary = MaterialTheme.colorScheme.primary
            val text = remember(lastScorer, prefix, primary) {
                buildAnnotatedString {
                    if (lastScorer == null || prefix == null) {
                        append(noScore)
                    } else {
                        append(prefix)
                        withStyle(SpanStyle(color = primary, fontWeight = FontWeight.Bold)) { append("+${lastScorer.points}") }
                        append(suffix)
                    }
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 12.dp),
            )
        }
    }
}

/** Timer + Undo / Save / New Game (RN `GameControls`). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameControls(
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
    val timerHeight = ButtonDefaults.MediumContainerHeight
    val timerDescription = stringResource(if (timerRunning) R.string.timer_pause else R.string.timer_start, timerLabel)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                feedback.perform(FeedbackKind.Selection)
                onToggleTimer()
            },
            shapes = ButtonDefaults.shapesFor(timerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(timerHeight, hasStartIcon = true),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = timerHeight)
                .semantics { contentDescription = timerDescription },
        ) {
            Icon(
                imageVector = if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.iconSizeFor(timerHeight)),
            )
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(timerHeight)))
            Text(
                text = timerLabel,
                style = ButtonDefaults.textStyleFor(timerHeight).copy(fontWeight = FontWeight.Bold),
            )
        }

        // Expressive button group: the pressed button widens; on very narrow windows / huge fonts items overflow
        // into a menu instead of clipping.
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
                        interactionSource = interaction,
                        modifier = Modifier.weight(1f).animateWidth(interaction).heightIn(min = 48.dp),
                    ) { ButtonContent(Icons.AutoMirrored.Filled.Undo, undoLabel) }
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
                        interactionSource = interaction,
                        modifier = Modifier.weight(1f).animateWidth(interaction).heightIn(min = 48.dp),
                    ) { ButtonContent(Icons.Filled.Save, saveLabel) }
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
                        interactionSource = interaction,
                        modifier = Modifier.weight(1f).animateWidth(interaction).heightIn(min = 48.dp),
                    ) { ButtonContent(Icons.Filled.Refresh, newGameLabel, bold = true) }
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
private fun ButtonContent(icon: ImageVector, label: String, bold: Boolean = false) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    Text(
        text = label,
        maxLines = 1,
        fontWeight = if (bold) FontWeight.Bold else null,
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
