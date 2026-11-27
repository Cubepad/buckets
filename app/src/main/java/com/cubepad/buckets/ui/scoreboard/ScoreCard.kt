package com.cubepad.buckets.ui.scoreboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cubepad.buckets.R
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.feedback.FeedbackKind
import com.cubepad.buckets.ui.feedback.LocalFeedback
import kotlinx.coroutines.delay

/** Card container whose border flashes primary whenever the score changes (RN `changeBorderColor`). */
@Composable
fun ScoreCardContainer(
    scoreA: Int,
    scoreB: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var lastScores by remember { mutableStateOf(scoreA to scoreB) }
    var flashing by remember { mutableStateOf(false) }
    LaunchedEffect(scoreA, scoreB) {
        if (lastScores != (scoreA to scoreB)) {
            lastScores = scoreA to scoreB
            flashing = true
            delay(600)
            flashing = false
        }
    }
    val container = MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor by animateColorAsState(
        targetValue = if (flashing) MaterialTheme.colorScheme.primary else container,
        animationSpec = tween(if (flashing) 300 else 250),
        label = "scoreBorder",
    )
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(2.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

/** Team names (tap to rename), the animated score and the lead bar. */
@Composable
fun ScoreHeader(
    state: ScoreboardUiState,
    onRenameRequest: (Team) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scoreDescription = stringResource(
        R.string.score_description,
        state.teamAName,
        state.scoreA,
        state.teamBName,
        state.scoreB,
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Team.entries.forEach { team ->
                TeamNameHeader(
                    name = state.teamName(team),
                    showEditHint = state.showEditHints,
                    onClick = { onRenameRequest(team) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = scoreDescription
                    liveRegion = LiveRegionMode.Polite
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedScore(state.scoreA, Modifier.weight(1f))
            Text(
                text = "-",
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            AnimatedScore(state.scoreB, Modifier.weight(1f))
        }
        if (state.showScoreProgress) {
            LeadProgressBar(
                scoreA = state.scoreA,
                scoreB = state.scoreB,
                leaderName = state.leader?.let(state::teamName),
                leader = state.leader,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun TeamNameHeader(
    name: String,
    showEditHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalFeedback.current
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.rename_team_action),
                onClick = {
                    feedback.perform(FeedbackKind.Selection)
                    onClick()
                },
            )
            .heightIn(min = 48.dp)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (showEditHint) {
            // Visual hint only: the whole header is the button, so the chip is not a separate a11y target.
            Surface(
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    text = stringResource(R.string.edit_hint),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** Score digit that slides up when it increases and down when it decreases (undo), like the RN pop animation. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedScore(score: Int, modifier: Modifier = Modifier) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = score,
        modifier = modifier,
        transitionSpec = {
            val increasing = targetState > initialState
            (slideInVertically(motion.defaultSpatialSpec()) { h -> if (increasing) h / 2 else -h / 2 } +
                fadeIn(motion.defaultEffectsSpec()))
                .togetherWith(
                    slideOutVertically(motion.defaultSpatialSpec()) { h -> if (increasing) -h / 2 else h / 2 } +
                        fadeOut(motion.fastEffectsSpec()),
                )
                .using(SizeTransform(clip = false))
        },
        label = "score",
    ) { value ->
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold, fontSize = 85.sp, lineHeight = 92.sp),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            // Shrinks to fit instead of clipping, so the scoreboard survives 200% font scale and 3-digit scores.
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 85.sp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** |A-B| / (A+B), filling from Team A's side when A leads and from Team B's side when B leads. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LeadProgressBar(
    scoreA: Int,
    scoreB: Int,
    leaderName: String?,
    leader: Team?,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = GameRules.leadProgress(scoreA, scoreB),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "lead",
    )
    val description = stringResource(R.string.lead_indicator_description)
    val stateText = if (leaderName == null) {
        stringResource(R.string.lead_state_tied)
    } else {
        stringResource(R.string.lead_state_leading, leaderName, kotlin.math.abs(scoreA - scoreB))
    }
    LinearWavyProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        // Static wave: no per-frame redraw while the scoreboard sits idle mid-game.
        waveSpeed = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = if (leader == Team.B) -1f else 1f }
            .semantics {
                contentDescription = description
                stateDescription = stateText
            },
    )
}

/** Two columns of +1 / +2 / +3: the most-tapped controls, so they are large expressive buttons. */
@Composable
fun ScoreButtonGrid(
    teamAName: String,
    teamBName: String,
    onScore: (Team, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Team.entries.forEach { team ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GameRules.POINT_VALUES.forEach { points ->
                    ScoreButton(
                        teamName = if (team == Team.A) teamAName else teamBName,
                        points = points,
                        onClick = { onScore(team, points) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScoreButton(teamName: String, points: Int, onClick: () -> Unit) {
    val feedback = LocalFeedback.current
    val height = ButtonDefaults.MediumContainerHeight
    val description = pluralStringResource(R.plurals.score_button_description, points, points, teamName)
    FilledTonalButton(
        onClick = {
            feedback.perform(if (points >= 3) FeedbackKind.Heavy else FeedbackKind.Medium)
            onClick()
        },
        // Round at rest, morphs to a squarer shape while pressed.
        shapes = ButtonDefaults.shapesFor(height),
        contentPadding = ButtonDefaults.contentPaddingFor(height),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .semantics { contentDescription = description },
    ) {
        Text(
            text = pluralStringResource(R.plurals.score_button_label, points, points),
            style = ButtonDefaults.textStyleFor(height),
            textAlign = TextAlign.Center,
        )
    }
}
