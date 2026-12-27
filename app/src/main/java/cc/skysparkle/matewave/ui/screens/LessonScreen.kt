package cc.skysparkle.matewave.ui.screens

import cc.skysparkle.matewave.ui.theme.Bad
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.ChessEngine
import cc.skysparkle.matewave.ui.components.AppIcon
import cc.skysparkle.matewave.ui.components.BoardArrow
import cc.skysparkle.matewave.ui.components.BoardScaffold
import cc.skysparkle.matewave.ui.components.ButtonIcon
import cc.skysparkle.matewave.ui.components.ChessBoardView
import cc.skysparkle.matewave.ui.components.GlassButton
import cc.skysparkle.matewave.ui.components.GlassCard
import cc.skysparkle.matewave.ui.components.GlassOutlinedButton
import cc.skysparkle.matewave.ui.components.TeacherBubble
import cc.skysparkle.matewave.ui.theme.ChessGreen
import cc.skysparkle.matewave.ui.theme.ink
import cc.skysparkle.matewave.viewmodel.LessonPhase
import cc.skysparkle.matewave.viewmodel.LessonsViewModel

private val WrongRed = Bad

@Composable
fun LessonScreen(viewModel: LessonsViewModel, lessonId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(lessonId) { viewModel.start(lessonId) }
    val state by viewModel.state.collectAsState()
    val lesson = state.lesson
    val step = state.step

    // "Correct +1" floats up from the square each time a new pop-up starts.
    val popup = remember { Animatable(1f) }
    LaunchedEffect(state.plusOneTick) {
        if (state.plusOneTick > 0) {
            popup.snapTo(0f)
            popup.animateTo(1f, tween(1000))
        }
    }
    val plusOneText = stringResource(R.string.lesson_plus_one)

    val arrows = remember(state.arrows) {
        state.arrows.map { BoardArrow(it.from, it.to, if (it.wrong) WrongRed else ChessGreen) }
    }

    BoardScaffold(
        title = lesson?.let { stringResource(it.titleRes) } ?: "",
        onBack = onBack,
        above = {
            if (lesson != null && state.bubbleRes != 0) {
                TeacherBubble(text = stringResource(state.bubbleRes), pose = state.pose)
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
                modifier = boardModifier,
                lastMove = state.lastMove,
                interactionEnabled = state.phase == LessonPhase.PLAYING,
                flashSquare = if (state.phase == LessonPhase.WRONG) state.wrongSquare else null,
                flashColor = WrongRed.copy(alpha = 0.55f),
                goalSquares = state.goalSquares,
                coordinates = if (lesson?.forceCoordinates == true) true else null,
                arrows = arrows,
                popupSquare = state.plusOneSquare,
                popupText = plusOneText,
                popupProgress = popup.value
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
                        Text(stringResource(R.string.lesson_back_to_path), maxLines = 1)
                    }
                }
            } else {
                if (state.challengeTotal > 0) {
                    ChallengeProgress(
                        label = if (step.goal != null) {
                            stringResource(R.string.lesson_challenge, state.challengeNumber, state.challengeTotal)
                        } else {
                            stringResource(R.string.lesson_explanation)
                        },
                        done = state.challengesDone,
                        total = state.challengeTotal
                    )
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

/** "Challenge 1/3" with a bar that fills as challenges are solved. */
@Composable
private fun ChallengeProgress(label: String, done: Int, total: Int) {
    val fraction by animateFloatAsState(
        targetValue = if (total == 0) 0f else done.toFloat() / total,
        animationSpec = tween(400),
        label = "challengeProgress"
    )
    Text(label, color = ink.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ink.copy(alpha = 0.15f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(10.dp))
                .background(ChessGreen)
        )
    }
}
