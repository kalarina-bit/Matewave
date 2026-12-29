package cc.skysparkle.matewave.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.analysis.MoveMark
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.ui.theme.ChessGreen
import cc.skysparkle.matewave.ui.theme.GlassShape
import cc.skysparkle.matewave.ui.theme.PanelBorder
import cc.skysparkle.matewave.ui.theme.glass
import cc.skysparkle.matewave.ui.theme.ink

/** The game as on a score sheet: number, White, Black. It keeps the last move in sight. */
@Composable
fun MoveTable(
    sans: List<String>,
    startBoard: Board,
    modifier: Modifier = Modifier,
    /** Leading moves that are opening theory; they are tinted in the list. */
    bookPlies: Int = 0,
    /** Stockfish's mark for each move, shown as a small badge after it. */
    marks: List<MoveMark?> = emptyList()
) {
    // A position with Black to move starts in the second column
    val skip = if (startBoard.sideToMove == PieceColor.WHITE) 0 else 1
    val rows = (sans.size + skip + 1) / 2
    val list = rememberLazyListState()
    LaunchedEffect(rows) { if (rows > 0) list.animateScrollToItem(rows - 1) }
    LazyColumn(
        state = list,
        modifier = modifier.glass().border(1.dp, PanelBorder, GlassShape),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        items(rows) { row ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${startBoard.fullmoveNumber + row}.",
                    color = ink.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.width(38.dp).padding(start = 4.dp)
                )
                for (column in 0..1) {
                    val index = row * 2 + column - skip
                    val san = sans.getOrNull(index)
                    if (san == null) Spacer(Modifier.weight(1f))
                    else MoveCell(san, index == sans.lastIndex, index < bookPlies, marks.getOrNull(index)?.takeIf { it != MoveMark.BOOK }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MoveCell(san: String, current: Boolean, book: Boolean, mark: MoveMark?, modifier: Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .then(if (current) Modifier.background(ChessGreen.copy(alpha = 0.45f)) else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            san,
            color = if (book) BookTint else ink,
            fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1
        )
        if (mark != null) Image(painterResource(mark.badgeRes), contentDescription = null, modifier = Modifier.size(16.dp))
    }
}
