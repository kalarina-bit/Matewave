package cc.skysparkle.matewave.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.ui.components.AppIcon
import cc.skysparkle.matewave.ui.components.BoardScaffold
import cc.skysparkle.matewave.ui.components.ButtonIcon
import cc.skysparkle.matewave.ui.components.ChessBoardView
import cc.skysparkle.matewave.ui.components.GlassButton
import cc.skysparkle.matewave.ui.components.GlassCard
import cc.skysparkle.matewave.ui.components.GlassOutlinedButton
import cc.skysparkle.matewave.ui.theme.ChessGreen
import cc.skysparkle.matewave.ui.theme.ink
import cc.skysparkle.matewave.viewmodel.LessonPhase
import cc.skysparkle.matewave.viewmodel.LessonsViewModel

private val WrongRed = Color(0xFFFF6B6B)

@Composable
fun LessonScreen(viewModel: LessonsViewModel, lessonId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(lessonId) { viewModel.start(lessonId) }
    val state by viewModel.state.collectAsState()
    val lesson = state.lesson
    val step = state.step

    BoardScaffold(
        title = lesson?.let { stringResource(it.titleRes) } ?: "",
        onBack = onBack,
        actions = {
            if (lesson != null) {
                Text(
                    stringResource(R.string.lesson_step_of, state.stepIndex + 1, lesson.steps.size),
                    color = ink.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        },
        board = { boardModifier ->
            ChessBoardView(
                board = state.board,
                selectedSquare = state.selectedSquare,
                legalTargets = state.legalTargets,
                kingInCheckSquare = remember(state.board) { ChessEngine.checkedKingSquare(state.board) },
                flipped = false,
                onSquareClick = viewModel::onSquareClicked,
                modifier = boardModifier.widthIn(max = 560.dp),
                lastMove = state.lastMove,
                interactionEnabled = state.phase == LessonPhase.PLAYING,
                flashSquare = if (state.phase == LessonPhase.WRONG) state.wrongSquare else null,
                flashColor = WrongRed.copy(alpha = 0.55f),
                goalSquares = state.goalSquares,
                coordinates = if (lesson?.forceCoordinates == true) true else null
            )
        }
    ) {
        if (lesson != null && step != null) {
            if (state.phase == LessonPhase.LESSON_DONE) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(R.drawable.ic_approve, size = 22.dp, tint = ChessGreen)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.lesson_complete_title), color = ink, style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.lesson_complete_text), color = ink.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassOutlinedButton(onClick = { viewModel.restartLesson() }, modifier = Modifier.weight(1f)) {
                        ButtonIcon(R.drawable.ic_replay)
                        Text(stringResource(R.string.lesson_repeat), color = ink, maxLines = 1)
                    }
                    GlassButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                        ButtonIcon(R.drawable.ic_next)
                        Text(stringResource(R.string.lesson_back_to_list), maxLines = 1)
                    }
                }
            } else {
                // Progress through the steps: one dot per step.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(lesson.steps.size) { i ->
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (i <= state.stepIndex) ChessGreen else ink.copy(alpha = 0.2f))
                        )
                    }
                }

                Text(stringResource(step.textRes), color = ink, style = MaterialTheme.typography.titleMedium)

                when (state.phase) {
                    LessonPhase.WRONG -> Text(
                        stringResource(R.string.lesson_wrong),
                        color = WrongRed,
                        style = MaterialTheme.typography.titleSmall
                    )
                    LessonPhase.STEP_DONE -> Text(
                        stringResource(R.string.lesson_step_done),
                        color = ChessGreen,
                        style = MaterialTheme.typography.titleSmall
                    )
                    else -> Unit
                }

                val isLast = state.stepIndex == lesson.steps.size - 1
                // Explanations can be skipped at any time; a challenge unlocks the button when solved.
                val canContinue = step.goal == null || state.phase == LessonPhase.STEP_DONE
                if (canContinue) {
                    GlassButton(onClick = { viewModel.next(context) }, modifier = Modifier.fillMaxWidth()) {
                        ButtonIcon(R.drawable.ic_next)
                        Text(
                            stringResource(if (isLast) R.string.lesson_finish else R.string.lesson_next),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
