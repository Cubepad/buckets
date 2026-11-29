package com.cubepad.buckets.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.cubepad.buckets.R
import com.cubepad.buckets.game.GameStats
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.Team

/**
 * Draws a game result as a 1080 x 1350 (4:5) image for sharing: logo, date, category and duration, both teams'
 * scores (winner highlighted), a score-flow chart and the largest leads. Always uses the Buckets brand colours so
 * shared cards look the same whatever theme the app is in. Runs off the main thread (plain Android Canvas).
 */
internal object ResultCardRenderer {
    private const val W = 1080
    private const val H = 1350
    private const val M = 72f

    private const val BG_TOP = 0xFF121A52.toInt()
    private const val BG_BOTTOM = 0xFF080B26.toInt()
    private const val TEAM_A = 0xFF2F6BF5.toInt()
    private const val TEAM_B = 0xFF2328B4.toInt()
    private const val LINE_A = 0xFF4F86FF.toInt()
    private const val LINE_B = 0xFFC5C8FF.toInt()
    private const val TEXT = 0xFFFFFFFF.toInt()
    private const val TEXT_MUTED = 0xFFC1C6EC.toInt()
    private const val TEXT_FAINT = 0xFF8A90BF.toInt()
    private const val GRID = 0x33C1C6EC

    fun render(context: Context, game: SavedGame): Bitmap {
        val stats = GameStats.from(game.scoreLog)
        val bitmap = createBitmap(W, H)
        val canvas = Canvas(bitmap)
        val fonts = Fonts(context)

        // Background
        Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, H.toFloat(), BG_TOP, BG_BOTTOM, Shader.TileMode.CLAMP)
        }.also { canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), it) }

        // Header: logo + name on the left, date on the right
        ContextCompat.getDrawable(context, R.drawable.about_logo)?.let { logo ->
            logo.setBounds(M.toInt(), 64, M.toInt() + 92, 156)
            logo.draw(canvas)
        }
        canvas.drawText(context.getString(R.string.app_name), M + 112, 128f, text(fonts.grotesk, 52f, TEXT))
        canvas.drawText(game.dateLabel, W - M, 124f, text(fonts.sans, 34f, TEXT_MUTED, Paint.Align.RIGHT))

        // Category and duration
        val meta = "${game.categoryName}  ·  ${game.duration}"
        canvas.drawText(meta, M, 236f, text(fonts.sansMedium, 36f, TEXT_MUTED))

        // Teams
        val winner = game.winner
        canvas.drawText(context.getString(R.string.share_final), M, 318f, text(fonts.sansMedium, 30f, TEXT_FAINT))
        teamRow(canvas, fonts, context, game.teamAName, game.scoreA, TEAM_A, top = 346f, isWinner = winner == Team.A, dim = winner == Team.B)
        teamRow(canvas, fonts, context, game.teamBName, game.scoreB, TEAM_B, top = 566f, isWinner = winner == Team.B, dim = winner == Team.A)

        // Score flow chart
        canvas.drawText(context.getString(R.string.stats_score_flow), M, 840f, text(fonts.sansMedium, 32f, TEXT_MUTED))
        val chart = RectF(M, 870f, W - M, 1140f)
        drawFlow(canvas, chart, stats, fonts, context)

        // Largest leads
        val leads = listOfNotNull(
            stats.largestLeadA?.let { "${ellipsize(game.teamAName, fonts.sans, 34f, 360f)} +${it.points}" },
            stats.largestLeadB?.let { "${ellipsize(game.teamBName, fonts.sans, 34f, 360f)} +${it.points}" },
        )
        if (leads.isNotEmpty()) {
            val label = context.getString(R.string.stats_largest_lead)
            canvas.drawText("$label:  ${leads.joinToString("   ·   ")}", M, 1212f, text(fonts.sans, 34f, TEXT))
        }

        // Footer
        canvas.drawText(
            context.getString(R.string.share_footer),
            W / 2f,
            1300f,
            text(fonts.sans, 28f, TEXT_FAINT, Paint.Align.CENTER),
        )
        return bitmap
    }

    private fun teamRow(
        canvas: Canvas,
        fonts: Fonts,
        context: Context,
        name: String,
        score: Int,
        color: Int,
        top: Float,
        isWinner: Boolean,
        dim: Boolean,
    ) {
        val rect = RectF(M, top, W - M, top + 196f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = if (dim) 150 else 255
        }
        canvas.drawRoundRect(rect, 56f, 56f, fill)
        val scoreText = score.toString()
        val scorePaint = text(fonts.grotesk, 132f, TEXT, Paint.Align.RIGHT)
        val scoreWidth = scorePaint.measureText(scoreText)
        canvas.drawText(scoreText, rect.right - 52f, rect.centerY() + 46f, scorePaint)

        val nameWidth = rect.width() - 52f - 48f - scoreWidth - 40f
        val namePaint = text(fonts.groteskSemi, 58f, TEXT)
        val nameY = if (isWinner) rect.centerY() - 4f else rect.centerY() + 20f
        canvas.drawText(ellipsize(name, namePaint.typeface, 58f, nameWidth), rect.left + 48f, nameY, namePaint)
        if (isWinner) {
            canvas.drawText(
                context.getString(R.string.share_winner),
                rect.left + 48f,
                nameY + 52f,
                text(fonts.sansMedium, 32f, 0xE6FFFFFF.toInt()),
            )
        }
    }

    /** Step chart of both scores over time (or basket number), like the in-app score flow. */
    private fun drawFlow(canvas: Canvas, area: RectF, stats: GameStats, fonts: Fonts, context: Context) {
        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GRID
            strokeWidth = 3f
        }
        canvas.drawLine(area.left, area.bottom, area.right, area.bottom, grid)
        canvas.drawLine(area.left, area.top, area.right, area.top, grid)
        if (!stats.hasScores) {
            canvas.drawText(
                context.getString(R.string.stats_no_baskets),
                area.centerX(),
                area.centerY(),
                text(fonts.sans, 32f, TEXT_FAINT, Paint.Align.CENTER),
            )
            return
        }
        val maxX = stats.maxX.coerceAtLeast(1).toFloat()
        val maxY = stats.maxScore.coerceAtLeast(1).toFloat()
        fun x(v: Int) = area.left + area.width() * v / maxX
        fun y(v: Int) = area.bottom - area.height() * v / maxY
        listOf(Team.B to LINE_B, Team.A to LINE_A).forEach { (team, color) ->
            val path = Path()
            stats.flow.forEachIndexed { index, point ->
                val value = if (team == Team.A) point.scoreA else point.scoreB
                if (index == 0) {
                    path.moveTo(x(point.x), y(value))
                } else {
                    val prev = stats.flow[index - 1]
                    path.lineTo(x(point.x), y(if (team == Team.A) prev.scoreA else prev.scoreB))
                    path.lineTo(x(point.x), y(value))
                }
            }
            path.lineTo(area.right, y(if (team == Team.A) stats.flow.last().scoreA else stats.flow.last().scoreB))
            canvas.drawPath(
                path,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    style = Paint.Style.STROKE
                    strokeWidth = 9f
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                },
            )
        }
    }

    private fun text(typeface: Typeface, size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = size
            this.color = color
            textAlign = align
        }

    private fun ellipsize(value: String, typeface: Typeface, size: Float, width: Float): String =
        TextUtils.ellipsize(value, text(typeface, size, TEXT), width.coerceAtLeast(40f), TextUtils.TruncateAt.END).toString()

    private class Fonts(context: Context) {
        val grotesk: Typeface = ResourcesCompat.getFont(context, R.font.space_grotesk_bold) ?: Typeface.DEFAULT_BOLD
        val groteskSemi: Typeface = ResourcesCompat.getFont(context, R.font.space_grotesk_semibold) ?: Typeface.DEFAULT_BOLD
        private val dmSans: Typeface = ResourcesCompat.getFont(context, R.font.dm_sans) ?: Typeface.DEFAULT
        val sans: Typeface = Typeface.create(dmSans, 400, false)
        val sansMedium: Typeface = Typeface.create(dmSans, 500, false)
    }
}
