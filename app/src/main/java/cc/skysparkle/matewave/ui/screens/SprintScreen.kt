package cc.skysparkle.matewave.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.training.SprintPhase
import cc.skysparkle.matewave.training.SprintRules
import cc.skysparkle.matewave.training.SprintState
import cc.skysparkle.matewave.training.SprintViewModel
import cc.skysparkle.matewave.ui.components.AppIcon
import cc.skysparkle.matewave.ui.components.BoardScaffold
import cc.skysparkle.matewave.ui.components.ButtonIcon
import cc.skysparkle.matewave.ui.components.ChessBoardView
import cc.skysparkle.matewave.ui.components.GlassButton
import cc.skysparkle.matewave.ui.components.PieceEmptyState
import cc.skysparkle.matewave.ui.components.PromotionDialog
import cc.skysparkle.matewave.ui.theme.Bad
import cc.skysparkle.matewave.ui.theme.DisplayFont
import cc.skysparkle.matewave.ui.theme.Lime
import cc.skysparkle.matewave.ui.theme.Surface2
import cc.skysparkle.matewave.ui.theme.ink

/** Three minutes of puzzles that keep getting harder; the third miss ends the run. */
@Composable
fun SprintScreen(viewModel: SprintViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    DisposableEffect(viewModel) { onDispose { viewModel.stop() } }

    if (state.phase == SprintPhase.READY) {
        PieceEmptyState(
            title = stringResource(R.string.sprint_title),
            heading = stringResource(R.string.sprint_heading),
            text = stringResource(R.string.sprint_text),
            onBack = onBack,
            piece = PieceType.QUEEN
        ) {
            if (state.best > 0) {
                Text(stringResource(R.string.sprint_best, state.best), color = Lime, style = MaterialTheme.typography.titleMedium)
            }
            StartButton(R.string.sprint_start, viewModel::start)
        }
        return
    }

    BoardScaffold(
        title = stringResource(R.string.sprint_title),
        onBack = onBack,
        above = { SprintStatus(state) },
        board = { boardModifier ->
            ChessBoardView(
                modifier = boardModifier,
                board = state.board,
                selectedSquare = state.input.selected,
                legalTargets = state.input.targets,
                kingInCheckSquare = remember(state.board) { ChessEngine.checkedKingSquare(state.board) },
                flipped = state.side == PieceColor.BLACK,
                onSquareClick = viewModel::tap,
                lastMove = state.lastMove,
                interactionEnabled = state.phase == SprintPhase.RUNNING && !state.busy && state.input.promotion == null,
                flashSquare = state.wrongSquare,
                flashColor = Bad.copy(alpha = 0.55f)
            )
        }
    ) {
        if (state.phase == SprintPhase.RUNNING) {
            Text(
                stringResource(if (state.side == PieceColor.WHITE) R.string.puzzle_find_best_white else R.string.puzzle_find_best_black),
                color = ink,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                stringResource(R.string.sprint_puzzle_rating, state.rating),
                color = ink.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            SprintResult(state)
            StartButton(R.string.sprint_again, viewModel::start)
        }
    }

    if (state.input.promotion != null) {
        PromotionDialog(color = state.side, onChoose = viewModel::promote, onDismiss = viewModel::cancelPromotion)
    }
}

@Composable
private fun StartButton(text: Int, onClick: () -> Unit) {
    GlassButton(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        ButtonIcon(R.drawable.ic_quick_game)
        Text(stringResource(text), style = MaterialTheme.typography.titleMedium)
    }
}

/** Solved, misses and time; the bar below runs out with the clock. */
@Composable
private fun SprintStatus(state: SprintState) {
    val seconds = ((state.millisLeft + 999) / 1000).toInt()
    val low = state.phase == SprintPhase.RUNNING && seconds <= 20
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppIcon(R.drawable.ic_puzzle, size = 24.dp, tint = Lime)
                Text("${state.solved}", color = ink, fontFamily = DisplayFont, style = MaterialTheme.typography.headlineMedium)
            }
            Text(
                "%d:%02d".format(seconds / 60, seconds % 60),
                color = if (low) Bad else ink,
                fontFamily = DisplayFont,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
            )
            val label = stringResource(R.string.sprint_misses, state.missed, SprintRules.LIVES)
            Row(
                modifier = Modifier.weight(1f).semantics { contentDescription = label },
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
            ) {
                repeat(SprintRules.LIVES) { i ->
                    AppIcon(R.drawable.ic_close, size = 24.dp, tint = if (i < state.missed) Bad else ink.copy(alpha = 0.22f))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Surface2)) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(state.millisLeft.toFloat() / SprintRules.MILLIS)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (low) Bad else Lime)
            )
        }
    }
}

@Composable
private fun SprintResult(state: SprintState) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${state.solved}", color = Lime, fontFamily = DisplayFont, style = MaterialTheme.typography.displayLarge.copy(lineHeight = 64.sp))
        Text(
            pluralStringResource(R.plurals.sprint_solved, state.solved),
            color = ink,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(if (state.newRecord) R.string.sprint_new_best else R.string.sprint_best, state.best),
            color = ink.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
