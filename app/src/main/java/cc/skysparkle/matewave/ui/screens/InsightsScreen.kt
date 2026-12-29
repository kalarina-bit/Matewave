package cc.skysparkle.matewave.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.data.GameHistory
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.stats.Insights
import cc.skysparkle.matewave.stats.Tally
import cc.skysparkle.matewave.ui.components.GlassCard
import cc.skysparkle.matewave.ui.components.GlassScaffold
import cc.skysparkle.matewave.ui.components.PieceEmptyState
import cc.skysparkle.matewave.ui.components.SectionCaption
import cc.skysparkle.matewave.ui.theme.Bad
import cc.skysparkle.matewave.ui.theme.DisplayFont
import cc.skysparkle.matewave.ui.theme.Good
import cc.skysparkle.matewave.ui.theme.Lime
import cc.skysparkle.matewave.ui.theme.Surface1
import cc.skysparkle.matewave.ui.theme.Surface2
import cc.skysparkle.matewave.ui.theme.ink
import kotlin.math.roundToInt

private val DrawGrey: Color get() = ink.copy(alpha = 0.42f)

/** Results by colour and by opening, and how accurate the reviewed games were. */
@Composable
fun InsightsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { GameHistory.load(context) }
    val entries by GameHistory.entries.collectAsState()
    val insights = remember(entries) { Insights.of(entries) }

    if (insights.total.games == 0) {
        PieceEmptyState(
            title = stringResource(R.string.insights_title),
            heading = stringResource(R.string.insights_empty_title),
            text = stringResource(R.string.insights_empty_text),
            onBack = onBack,
            piece = PieceType.ROOK
        )
        return
    }

    GlassScaffold(
        title = stringResource(R.string.insights_title),
        onBack = onBack,
        side = {
            if (insights.openings.isNotEmpty()) {
                SectionCaption(stringResource(R.string.insights_openings))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        insights.openings.forEach { (name, tally) -> TallyRow(name, tally) }
                    }
                }
            }

            SectionCaption(stringResource(R.string.insights_accuracy))
            if (insights.accuracy.size < 2) {
                Text(stringResource(R.string.insights_accuracy_empty), color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
            } else {
                AccuracyChart(insights.accuracy)
            }
        }
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${insights.total.score}%", color = Lime, fontFamily = DisplayFont, style = MaterialTheme.typography.displayMedium)
            Text(
                stringResource(R.string.insights_score_hint, insights.total.games),
                color = ink.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(bottom = 8.dp)
            )
        }
        ResultBar(insights.total, height = 16)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Legend(Good, stringResource(R.string.insights_wins, insights.total.wins))
            Legend(DrawGrey, stringResource(R.string.insights_draws, insights.total.draws))
            Legend(Bad, stringResource(R.string.insights_losses, insights.total.losses))
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberCard(stringResource(R.string.insights_streak), "${insights.bestStreak}", Modifier.weight(1f))
            NumberCard(stringResource(R.string.insights_length), "${insights.averageMoves}", Modifier.weight(1f))
        }

        SectionCaption(stringResource(R.string.insights_by_colour))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TallyRow(stringResource(R.string.color_white), insights.white)
                TallyRow(stringResource(R.string.color_black), insights.black)
            }
        }
    }
}

@Composable
private fun NumberCard(label: String, value: String, modifier: Modifier) {
    GlassCard(modifier) {
        Text(value, color = ink, fontFamily = DisplayFont, style = MaterialTheme.typography.headlineMedium)
        Text(label, color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(text, color = ink.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TallyRow(name: String, tally: Tally) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                name, color = ink, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                stringResource(R.string.home_history_count, tally.games),
                color = ink.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 10.dp)
            )
            Text("${tally.score}%", color = ink, style = MaterialTheme.typography.titleSmall)
        }
        ResultBar(tally, height = 8)
    }
}

/** Wins, draws and losses as one bar, with a small gap between the parts. */
@Composable
private fun ResultBar(tally: Tally, height: Int) {
    val label = listOf(
        stringResource(R.string.insights_wins, tally.wins),
        stringResource(R.string.insights_draws, tally.draws),
        stringResource(R.string.insights_losses, tally.losses)
    ).joinToString(", ")
    Row(
        modifier = Modifier.fillMaxWidth().height(height.dp).semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val parts = listOf(tally.wins to Good, tally.draws to DrawGrey, tally.losses to Bad).filter { it.first > 0 }
        if (parts.isEmpty()) Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(Surface2))
        parts.forEach { (count, color) ->
            Box(Modifier.weight(count.toFloat()).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(color))
        }
    }
}

/** Accuracy of the last reviewed games as a line; the first and the last value are written out. */
@Composable
private fun AccuracyChart(values: List<Double>) {
    val low = (values.min() - 5).coerceAtLeast(0.0).let { (it / 10).toInt() * 10.0 }
    val line = Lime
    val grid = ink.copy(alpha = 0.12f)
    val face = Surface1
    val average = values.average().roundToInt()
    val label = stringResource(R.string.insights_accuracy_average, average)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = ink, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("${values.first().roundToInt()}% → ${values.last().roundToInt()}%", color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
        }
        Canvas(
            Modifier.fillMaxWidth().padding(top = 12.dp).height(120.dp).semantics { contentDescription = label }
        ) {
            val pad = 6.dp.toPx()
            val w = size.width - 2 * pad
            val h = size.height - 2 * pad
            fun point(i: Int) = Offset(pad + w * i / (values.size - 1), pad + (h * (1 - (values[i] - low) / (100 - low))).toFloat())
            for (i in 0..2) drawLine(grid, Offset(0f, pad + h * i / 2), Offset(size.width, pad + h * i / 2), 1.dp.toPx())
            val path = Path()
            values.indices.forEach { i -> point(i).let { if (i == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) } }
            drawPath(path, line, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            for (i in values.indices) {
                drawCircle(face, 6.dp.toPx(), point(i))
                drawCircle(line, 4.dp.toPx(), point(i))
            }
        }
        Row {
            Text("${low.roundToInt()}–100%", color = ink.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.insights_accuracy_games, values.size), color = ink.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall)
        }
    }
}
