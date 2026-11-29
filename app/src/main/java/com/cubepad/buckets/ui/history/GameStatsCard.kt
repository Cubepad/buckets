package com.cubepad.buckets.ui.history

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cubepad.buckets.R
import com.cubepad.buckets.game.DurationFormat
import com.cubepad.buckets.game.GameStats
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.theme.palette

/**
 * Game stats at the top of the game log: a score-flow chart (both teams' scores over the game clock, as steps, drawn
 * in when it appears) and each team's largest lead with the score when it happened.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameStatsCard(game: SavedGame, modifier: Modifier = Modifier) {
    val stats = remember(game.scoreLog) { GameStats.from(game.scoreLog) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.stats_score_flow),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (stats.xIsSeconds) {
                        "${stringResource(R.string.stats_axis_time)} · ${DurationFormat.format(stats.maxX)}"
                    } else {
                        stringResource(R.string.stats_axis_baskets)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ScoreFlowChart(game, stats)
            LeadRow(Team.A, game.teamAName, stats.largestLeadA)
            LeadRow(Team.B, game.teamBName, stats.largestLeadB)
        }
    }
}

@Composable
private fun ScoreFlowChart(game: SavedGame, stats: GameStats) {
    val colorA = Team.A.palette.mark
    val colorB = Team.B.palette.mark
    val grid = MaterialTheme.colorScheme.outlineVariant
    val description = stringResource(R.string.stats_chart_description, game.teamAName, game.scoreA, game.teamBName, game.scoreB)
    val reveal = remember(game.id) { Animatable(0f) }
    LaunchedEffect(game.id) { reveal.animateTo(1f, tween(durationMillis = 900)) }

    if (!stats.hasScores) {
        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.stats_no_baskets),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(160.dp)
            .semantics { contentDescription = description },
    ) {
        val inset = 6.dp.toPx()
        val left = inset
        val right = size.width - inset
        val top = inset
        val bottom = size.height - inset
        val maxX = stats.maxX.coerceAtLeast(1).toFloat()
        val maxY = stats.maxScore.coerceAtLeast(1).toFloat()
        fun x(v: Int) = left + (right - left) * v / maxX
        fun y(v: Int) = bottom - (bottom - top) * v / maxY

        // Light gridlines at 0, half and the top score.
        listOf(0f, 0.5f, 1f).forEach { f ->
            val gy = bottom - (bottom - top) * f
            drawLine(grid, Offset(left, gy), Offset(right, gy), strokeWidth = 1.dp.toPx())
        }

        fun stepPath(team: Team): Path = Path().apply {
            stats.flow.forEachIndexed { index, point ->
                val value = if (team == Team.A) point.scoreA else point.scoreB
                if (index == 0) {
                    moveTo(x(point.x), y(value))
                } else {
                    val prev = stats.flow[index - 1]
                    lineTo(x(point.x), y(if (team == Team.A) prev.scoreA else prev.scoreB))
                    lineTo(x(point.x), y(value))
                }
            }
            val last = stats.flow.last()
            lineTo(right, y(if (team == Team.A) last.scoreA else last.scoreB))
        }

        val stroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Revealed left to right as it appears.
        clipRect(right = left + (right - left) * reveal.value + stroke.width) {
            drawPath(stepPath(Team.B), colorB, style = stroke)
            drawPath(stepPath(Team.A), colorA, style = stroke)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LeadRow(team: Team, name: String, lead: GameStats.Lead?) {
    val description = if (lead == null) {
        "$name: ${stringResource(R.string.stats_never_led)}"
    } else {
        stringResource(R.string.stats_lead_description, name, lead.points)
    }
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(12.dp).background(team.palette.mark, CircleShape))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (lead == null) {
                    stringResource(R.string.stats_never_led)
                } else {
                    buildString {
                        append(stringResource(R.string.stats_largest_lead))
                        append(" · ")
                        append(stringResource(R.string.stats_lead_at, lead.scoreA, lead.scoreB))
                        lead.elapsedSeconds?.let { append(" · ").append(DurationFormat.format(it)) }
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (lead != null) {
            Text(
                stringResource(R.string.stats_lead_value, lead.points),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = team.palette.mark,
            )
        }
    }
}
