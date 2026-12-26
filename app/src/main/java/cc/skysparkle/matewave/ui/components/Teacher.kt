package cc.skysparkle.matewave.ui.components

import cc.skysparkle.matewave.ui.theme.Bad
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.settings.PieceSetState
import cc.skysparkle.matewave.ui.theme.ChessGreen
import cc.skysparkle.matewave.ui.theme.Surface2
import cc.skysparkle.matewave.ui.theme.ink

/**
 * The poses of the teacher. The artwork for each pose is looked up as the drawable
 * `teacher_<key>`; until it exists a knight in a coloured ring stands in for the teacher.
 */
enum class TeacherPose(val key: String) {
    HELLO("hello"),
    EXPLAIN("explain"),
    CORRECT("correct"),
    MISTAKE("mistake"),
    THINKING("thinking"),
    POINTING("pointing"),
    DONE("done"),
    RETRY("retry")
}

private val MistakeRed = Bad

@Composable
fun TeacherAvatar(pose: TeacherPose, size: Dp = 72.dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val artwork = remember(pose) {
        context.resources.getIdentifier("teacher_${pose.key}", "drawable", context.packageName)
    }
    if (artwork != 0) {
        Image(
            painter = painterResource(artwork),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
        return
    }
    // Stand-in: the knight of the chosen piece set, ringed in green (good), red (mistake) or neutral.
    val ring = when (pose) {
        TeacherPose.CORRECT, TeacherPose.DONE -> ChessGreen
        TeacherPose.MISTAKE -> MistakeRed
        else -> ink.copy(alpha = 0.35f)
    }
    val pieceSet = PieceSetState.current
    val knight = remember(pieceSet) {
        PieceImages.get(context, pieceSet)[PieceImages.indexOf(PieceType.KNIGHT, PieceColor.WHITE)]
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Surface2)
            .border(BorderStroke(3.dp, ring), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = knight,
            contentDescription = null,
            modifier = Modifier.size(size * 0.78f)
        )
    }
}

/** The teacher with a speech bubble. The text changes with every move of the learner. */
@Composable
fun TeacherBubble(text: String, pose: TeacherPose, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeacherAvatar(pose)
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp))
                .background(Surface2)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(text, color = ink, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
