package cc.skysparkle.matewave.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.settings.PieceSetState
import cc.skysparkle.matewave.ui.theme.ink

/** A screen with nothing on it yet: a piece, what will be here and how it gets there. */
@Composable
fun PieceEmptyState(
    title: String,
    heading: String,
    text: String,
    onBack: () -> Unit,
    piece: PieceType = PieceType.KNIGHT,
    action: (@Composable () -> Unit)? = null
) {
    GlassScaffold(title = title, onBack = onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 48.dp, start = 12.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painterResource(PieceSetState.current.res(piece, PieceColor.WHITE)),
                contentDescription = null,
                modifier = Modifier.size(148.dp)
            )
            Text(heading, color = ink, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(text, color = ink.copy(alpha = 0.72f), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            action?.invoke()
        }
    }
}
