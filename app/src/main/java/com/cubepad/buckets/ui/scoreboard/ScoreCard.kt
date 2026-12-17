package com.cubepad.buckets.ui.scoreboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.launch
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cubepad.buckets.R
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.feedback.FeedbackKind
import com.cubepad.buckets.ui.feedback.LocalFeedback
import com.cubepad.buckets.ui.theme.palette
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * One team's side of the scoreboard: name (tap to rename), animated score and its +1/+2/+3 buttons, all in the
 * team's color family so it's obvious at a glance which side a tap scores for. The outline flashes when this
 * team scores (RN `changeBorderColor`).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TeamPanel(
    team: Team,
    name: String,
    score: Int,
    showEditHint: Boolean,
    onRename: () -> Unit,
    onScore: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Quick-score buttons for the scoring mode: +1/+2/+3 or +1/+2. */
    pointValues: List<Int> = GameRules.POINT_VALUES,
    buttonHeight: Dp = ButtonDefaults.MediumContainerHeight,
    /** When the panel is taller than its content: name at the top, score centred, buttons at the bottom. */
    spreadContent: Boolean = false,
    /** Short windows: the score buttons side by side ("+1" "+2" "+3") instead of stacked. */
    buttonsInRow: Boolean = false,
) {
    val palette = team.palette
    var lastScore by remember { mutableIntStateOf(score) }
    var flashing by remember { mutableStateOf(false) }
    // "+N" bubble that floats up out of the panel, and a springy bump of the whole panel, on every basket.
    var bubblePoints by remember { mutableIntStateOf(0) }
    val bubble = remember { Animatable(1f) }
    val bump = remember { Animatable(1f) }
    LaunchedEffect(score) {
        if (score != lastScore) {
            val delta = score - lastScore
            lastScore = score
            flashing = true
            if (delta > 0) {
                bubblePoints = delta
                launch {
                    bubble.snapTo(0f)
                    bubble.animateTo(1f, tween(durationMillis = 1000, easing = LinearOutSlowInEasing))
                }
                launch {
                    bump.snapTo(1.04f)
                    bump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
            }
            delay(600)
            flashing = false
        }
    }
    val outline by animateColorAsState(
        targetValue = if (flashing) palette.accent else palette.container,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "panelOutline",
    )

    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = bump.value
            scaleY = bump.value
        },
        shape = MaterialTheme.shapes.extraLarge,
        color = palette.container,
        contentColor = palette.onContainer,
        border = BorderStroke(3.dp, outline),
    ) {
        // Passes the panel's min size on to the content, so spreadContent can fill a full-height panel.
        Box(propagateMinConstraints = true) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (spreadContent) Arrangement.SpaceBetween else Arrangement.spacedBy(8.dp),
            ) {
                TeamNameButton(name, showEditHint, onRename)
                AnimatedScore(team = team, name = name, score = score)
                if (buttonsInRow) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pointValues.forEach { points ->
                            ScoreButton(team, name, points, 48.dp, Modifier.weight(1f), shortLabel = true) { onScore(points) }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pointValues.forEach { points ->
                            ScoreButton(team, name, points, buttonHeight) { onScore(points) }
                        }
                    }
                }
            }
            // "+N" pill in the top-end corner (beside the name, never over the score digits): pops in, drifts up a
            // little and fades. Decorative; the score itself is announced by AnimatedScore.
            if (bubble.value < 1f && bubblePoints > 0) {
                Surface(
                    shape = CircleShape,
                    color = palette.accent,
                    contentColor = palette.onAccent,
                    modifier = Modifier
                        .wrapContentSize(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 14.dp)
                        .clearAndSetSemantics { }
                        .graphicsLayer {
                            val p = bubble.value
                            val appear = (p / 0.18f).coerceAtMost(1f)
                            translationY = -p * 18.dp.toPx()
                            alpha = if (p < 0.65f) appear else (1f - p) / 0.35f
                            val s = 0.6f + 0.4f * appear
                            scaleX = s
                            scaleY = s
                        },
                ) {
                    Text(
                        text = "+$bubblePoints",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamNameButton(name: String, showEditHint: Boolean, onClick: () -> Unit) {
    val feedback = LocalFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (showEditHint) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

/** Score digits slide up when the score increases and down when it decreases (undo). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedScore(team: Team, name: String, score: Int) {
    val motion = MaterialTheme.motionScheme
    val description = pluralStringResource(R.plurals.team_score_description, score, name, score)
    AnimatedContent(
        targetState = score,
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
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
        label = "score-${team.name}",
    ) { value ->
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.displayLargeEmphasized,
            textAlign = TextAlign.Center,
            maxLines = 1,
            // Shrinks to fit instead of clipping: survives 200% font scale and three-digit scores.
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 88.sp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScoreButton(
    team: Team,
    teamName: String,
    points: Int,
    height: Dp,
    modifier: Modifier = Modifier,
    /** "+2" instead of "+2 Points", for narrow buttons. */
    shortLabel: Boolean = false,
    onClick: () -> Unit,
) {
    val feedback = LocalFeedback.current
    val palette = team.palette
    val description = pluralStringResource(R.plurals.score_button_description, points, points, teamName)
    Button(
        onClick = {
            feedback.perform(if (points >= 3) FeedbackKind.Heavy else FeedbackKind.Medium)
            onClick()
        },
        // Round at rest, morphs squarer while pressed.
        shapes = ButtonDefaults.shapesFor(height),
        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        contentPadding = if (shortLabel) PaddingValues(horizontal = 4.dp) else ButtonDefaults.contentPaddingFor(height),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .semantics { contentDescription = description },
    ) {
        Text(
            text = if (shortLabel) {
                stringResource(R.string.score_button_label_short, points)
            } else {
                pluralStringResource(R.plurals.score_button_label, points, points)
            },
            maxLines = if (shortLabel) 1 else Int.MAX_VALUE,
            style = ButtonDefaults.textStyleFor(height),
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Lead indicator: |A-B| / (A+B), filling from Team A's side in Team A's color when A leads and from Team B's side
 * in Team B's color when B leads, with a caption ("Riverside leads by 3" / "Tied").
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LeadIndicator(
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
    val color by animateColorAsState((leader ?: Team.A).palette.accent, label = "leadColor")
    val caption = if (leaderName == null) {
        stringResource(R.string.lead_state_tied)
    } else {
        stringResource(R.string.lead_state_leading, leaderName, abs(scoreA - scoreB))
    }
    val description = stringResource(R.string.lead_indicator_description)
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            stateDescription = caption
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LinearWavyProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = color,
            // Static wave: no per-frame redraw while the scoreboard sits idle mid-game.
            waveSpeed = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = if (leader == Team.B) -1f else 1f },
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
