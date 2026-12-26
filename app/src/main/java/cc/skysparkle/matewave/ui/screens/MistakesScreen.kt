package cc.skysparkle.matewave.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.training.MistakeStage
import cc.skysparkle.matewave.training.MistakesViewModel
import cc.skysparkle.matewave.ui.components.AppIcon
import cc.skysparkle.matewave.ui.components.BoardArrow
import cc.skysparkle.matewave.ui.components.BoardScaffold
import cc.skysparkle.matewave.ui.components.ButtonIcon
import cc.skysparkle.matewave.ui.components.ChessBoardView
import cc.skysparkle.matewave.ui.components.GlassButton
import cc.skysparkle.matewave.ui.components.GlassOutlinedButton
import cc.skysparkle.matewave.ui.components.PieceEmptyState
import cc.skysparkle.matewave.ui.components.PromotionDialog
import cc.skysparkle.matewave.ui.theme.Bad
import cc.skysparkle.matewave.ui.theme.Good
import cc.skysparkle.matewave.ui.theme.ink

private val PlayedArrow = Color(0xD9D8492C)
private val BetterArrow = Color(0xE0428A5B)

/** The player's own mistakes as positions to solve: what was played, and what would have been better. */
@Composable
fun MistakesScreen(viewModel: MistakesViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val board = state.board
    val mistake = state.mistake

    if (board == null || mistake == null) {
        PieceEmptyState(
            title = stringResource(R.string.mistakes_title),
            heading = stringResource(if (state.fixed > 0) R.string.mistakes_all_done else R.string.mistakes_empty_title),
            text = stringResource(R.string.mistakes_empty_text),
            onBack = onBack
        )
        return
    }
    val side = state.start?.sideToMove ?: PieceColor.WHITE
    val finished = state.stage == MistakeStage.SOLVED || state.stage == MistakeStage.SHOWN

    BoardScaffold(
        title = stringResource(R.string.mistakes_title),
        onBack = onBack,
        actions = {
            Text(
                stringResource(R.string.mistakes_left, state.left),
                color = ink.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(end = 14.dp)
            )
        },
        board = { boardModifier ->
            ChessBoardView(
                modifier = boardModifier,
                board = board,
                selectedSquare = state.input.selected,
                legalTargets = state.input.targets,
                kingInCheckSquare = remember(board) { ChessEngine.checkedKingSquare(board) },
                flipped = side == PieceColor.BLACK,
                onSquareClick = viewModel::tap,
                lastMove = state.lastMove,
                interactionEnabled = state.stage == MistakeStage.THINK && state.input.promotion == null,
                flashSquare = state.lastMove?.to?.takeIf { state.stage == MistakeStage.WRONG || state.stage == MistakeStage.SOLVED },
                flashColor = if (state.stage == MistakeStage.WRONG) Bad.copy(alpha = 0.55f) else Good.copy(alpha = 0.5f),
                arrows = remember(state.stage, mistake) {
                    val played = Move.fromUci(mistake.played)
                    val best = Move.fromUci(mistake.best)
                    when (state.stage) {
                        // The move from the game shows what not to repeat
                        MistakeStage.THINK -> listOf(BoardArrow(played.from, played.to, PlayedArrow))
                        MistakeStage.SHOWN -> listOf(
                            BoardArrow(played.from, played.to, PlayedArrow), BoardArrow(best.from, best.to, BetterArrow)
                        )
                        else -> emptyList()
                    }
                }
            )
        }
    ) {
        val (icon, text, color) = when (state.stage) {
            MistakeStage.THINK, MistakeStage.CHECKING ->
                Triple(null, stringResource(if (side == PieceColor.WHITE) R.string.puzzle_find_best_white else R.string.puzzle_find_best_black), ink)
            MistakeStage.WRONG -> Triple(R.drawable.ic_cancel, stringResource(R.string.puzzle_wrong_move), Bad)
            MistakeStage.SOLVED -> Triple(R.drawable.ic_approve, stringResource(R.string.mistakes_solved), Good)
            MistakeStage.SHOWN -> Triple(R.drawable.ic_lightbulb, stringResource(R.string.mistakes_answer, state.bestSan), ink)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (icon != null) AppIcon(icon, size = 22.dp, tint = color)
            Text(text, color = color, style = MaterialTheme.typography.titleMedium)
        }
        Text(
            when (state.stage) {
                MistakeStage.CHECKING -> stringResource(R.string.mistakes_checking)
                MistakeStage.SOLVED -> stringResource(R.string.mistakes_solved_hint, state.playedSan)
                MistakeStage.SHOWN -> stringResource(R.string.mistakes_shown_hint)
                else -> stringResource(R.string.mistakes_played, state.playedSan)
            },
            color = ink.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyMedium
        )
        if (finished) {
            GlassButton(onClick = viewModel::next, modifier = Modifier.fillMaxWidth()) {
                ButtonIcon(R.drawable.ic_next)
                Text(stringResource(R.string.mistakes_next), style = MaterialTheme.typography.titleMedium)
            }
        } else {
            GlassOutlinedButton(onClick = viewModel::showAnswer, modifier = Modifier.fillMaxWidth()) {
                ButtonIcon(R.drawable.ic_lightbulb)
                Text(stringResource(R.string.mistakes_show), color = ink, style = MaterialTheme.typography.labelLarge)
            }
        }
        if (state.fixed > 0) {
            Text(
                stringResource(R.string.mistakes_fixed, state.fixed),
                color = ink.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (state.input.promotion != null) {
        PromotionDialog(color = side, onChoose = viewModel::promote, onDismiss = viewModel::cancelPromotion)
    }
}
