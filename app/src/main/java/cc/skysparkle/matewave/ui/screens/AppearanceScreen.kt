package cc.skysparkle.matewave.ui.screens

import cc.skysparkle.matewave.ui.theme.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import cc.skysparkle.matewave.settings.PieceSetRewards
import cc.skysparkle.matewave.ui.theme.GlassShape
import cc.skysparkle.matewave.ui.theme.glass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import cc.skysparkle.matewave.ui.theme.AppPalette
import cc.skysparkle.matewave.ui.theme.AppStyle
import cc.skysparkle.matewave.ui.theme.AppThemeState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.settings.BoardAppearance
import cc.skysparkle.matewave.settings.BoardTheme
import cc.skysparkle.matewave.settings.PieceSet
import cc.skysparkle.matewave.settings.PieceSetState
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.ui.components.GlassCard
import cc.skysparkle.matewave.ui.components.GlassScaffold
import cc.skysparkle.matewave.ui.theme.PanelBorder

@Composable
fun AppearanceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val appearance = remember { BoardAppearance(context) }

    var theme by remember { mutableStateOf(appearance.theme) }
    var coords by remember { mutableStateOf(appearance.showCoordinates) }
    var lastMove by remember { mutableStateOf(appearance.showLastMove) }
    var checkGlow by remember { mutableStateOf(appearance.showCheckHighlight) }
    var openingBar by remember { mutableStateOf(appearance.showOpening) }
    var premovesOn by remember { mutableStateOf(appearance.premoves) }
    var faceToFaceOn by remember { mutableStateOf(appearance.faceToFace) }
    var analysisOn by remember { mutableStateOf(cc.skysparkle.matewave.analysis.AnalysisSettings.enabled(context)) }
    var lichessOn by remember { mutableStateOf(cc.skysparkle.matewave.lichess.LichessSettings.enabled(context)) }

    val wide = cc.skysparkle.matewave.ui.components.isWide()
    val toggles: @Composable () -> Unit = {
        AppearanceToggle(
            icon = R.drawable.ic_coordinates,
            title = stringResource(R.string.appearance_coordinates),
            subtitle = stringResource(R.string.appearance_coordinates_hint),
            checked = coords
        ) { coords = it; appearance.showCoordinates = it }

        AppearanceToggle(
            icon = R.drawable.ic_last_move,
            title = stringResource(R.string.appearance_last_move),
            subtitle = stringResource(R.string.appearance_last_move_hint),
            checked = lastMove
        ) { lastMove = it; appearance.showLastMove = it }

        AppearanceToggle(
            icon = R.drawable.ic_check_alert,
            title = stringResource(R.string.appearance_check),
            subtitle = stringResource(R.string.appearance_check_hint),
            checked = checkGlow
        ) { checkGlow = it; appearance.showCheckHighlight = it }

        AppearanceToggle(
            icon = R.drawable.ic_move_list,
            title = stringResource(R.string.appearance_opening_in_game),
            subtitle = stringResource(R.string.appearance_opening_in_game_hint),
            checked = openingBar
        ) { openingBar = it; appearance.showOpening = it }

        AppearanceToggle(
            icon = R.drawable.ic_speed,
            title = stringResource(R.string.appearance_premoves),
            subtitle = stringResource(R.string.appearance_premoves_hint),
            checked = premovesOn
        ) { premovesOn = it; appearance.premoves = it }

        AppearanceToggle(
            icon = R.drawable.ic_flip,
            title = stringResource(R.string.appearance_face_to_face),
            subtitle = stringResource(R.string.appearance_face_to_face_hint),
            checked = faceToFaceOn
        ) { faceToFaceOn = it; appearance.faceToFace = it }

        AppearanceToggle(
            icon = R.drawable.ic_review,
            title = stringResource(R.string.appearance_stockfish),
            subtitle = stringResource(R.string.appearance_stockfish_hint),
            checked = analysisOn
        ) { analysisOn = it; cc.skysparkle.matewave.analysis.AnalysisSettings.setEnabled(context, it) }

        AppearanceToggle(
            icon = R.drawable.ic_spectators,
            title = stringResource(R.string.settings_lichess_live),
            subtitle = stringResource(R.string.settings_lichess_live_subtitle),
            checked = lichessOn
        ) { lichessOn = it; cc.skysparkle.matewave.lichess.LichessSettings.setEnabled(context, it) }

        Text(
            stringResource(R.string.appearance_restart_hint),
            color = ink.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodySmall
        )
    }

    // On a wide screen the pieces have a column of their own, so a new set is seen at once.
    GlassScaffold(
        title = stringResource(R.string.appearance_title),
        onBack = onBack,
        side = {
            Heading(R.string.appearance_pieces)
            val stepsDone = PieceSetRewards.stepsDone
            ChoiceGrid(PieceSet.entries, minCell = 150.dp) { candidate, cell ->
                val unlocked = PieceSetRewards.isUnlocked(candidate)
                val lockedText = stringResource(R.string.piece_set_locked, candidate.stepsToUnlock, stepsDone)
                ChoiceCard(
                    selected = candidate == PieceSetState.current,
                    modifier = cell.alpha(if (unlocked) 1f else 0.55f),
                    onClick = {
                        if (!unlocked) {
                            android.widget.Toast.makeText(context, lockedText, android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            PieceSetState.select(context, candidate)
                            // Decode the pictures now, so the next board opens without a pause.
                            val appContext = context.applicationContext
                            kotlin.concurrent.thread(isDaemon = true) {
                                runCatching { cc.skysparkle.matewave.ui.components.PieceImages.get(appContext, candidate) }
                            }
                        }
                    }
                ) {
                    PieceSetPreview(candidate, theme)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChoiceName(stringResource(candidate.titleRes), candidate == PieceSetState.current, Modifier.weight(1f))
                        if (!unlocked) {
                            cc.skysparkle.matewave.ui.components.AppIcon(R.drawable.ic_encrypted, size = 16.dp, tint = ink.copy(alpha = 0.7f))
                            Text("$stepsDone/${candidate.stepsToUnlock}", color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (!wide) toggles()
        }
    ) {
        Heading(R.string.app_style_title)
        StylePicker()

        Heading(R.string.appearance_board_theme)
        ChoiceGrid(BoardTheme.entries, minCell = 150.dp) { candidate, cell ->
            ChoiceCard(
                selected = candidate == theme,
                modifier = cell,
                onClick = {
                    theme = candidate
                    appearance.theme = candidate
                }
            ) {
                ThemePreview(candidate)
                ChoiceName(stringResource(candidate.titleRes), candidate == theme)
            }
        }
        if (wide) toggles()
    }
}

@Composable
private fun Heading(titleRes: Int) = Text(stringResource(titleRes), color = ink, style = MaterialTheme.typography.titleMedium)

@Composable
private fun ChoiceName(text: String, selected: Boolean, modifier: Modifier = Modifier) = Text(
    text,
    color = if (selected) cc.skysparkle.matewave.ui.theme.ChessGreen else ink,
    style = MaterialTheme.typography.titleSmall,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier
)

/** As many equal cells in a row as fit: two on a phone, more on a tablet. */
@Composable
private fun <T> ChoiceGrid(items: List<T>, minCell: Dp, cell: @Composable (T, Modifier) -> Unit) {
    val gap = 10.dp
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = ((maxWidth + gap) / (minCell + gap)).toInt().coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            items.chunked(columns).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { cell(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ChoiceCard(selected: Boolean, modifier: Modifier, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .glass()
            .border(if (selected) 2.dp else 1.dp, if (selected) cc.skysparkle.matewave.ui.theme.ChessGreen else PanelBorder, GlassShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        content = content
    )
}

/** App colour styles as swatches, three per row; the device style follows the wallpaper. */
@Composable
private fun StylePicker() {
    val context = LocalContext.current
    val selected = AppThemeState.style
    val styles = remember { AppStyle.available }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        styles.chunked(3).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { style ->
                    StyleSwatch(
                        style = style,
                        palette = remember(style) { AppThemeState.paletteFor(context, style) },
                        selected = style == selected,
                        modifier = Modifier.weight(1f),
                        onClick = { AppThemeState.select(context, style) }
                    )
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (selected == AppStyle.DEVICE) {
            Text(
                stringResource(R.string.app_style_device_hint),
                color = ink.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun StyleSwatch(
    style: AppStyle,
    palette: AppPalette,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(palette.surface1)
            .border(if (selected) 2.dp else 1.dp, if (selected) palette.accent else PanelBorder, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    cc.skysparkle.matewave.ui.components.AppIcon(
                        R.drawable.ic_check_box, size = 20.dp, tint = palette.onAccent
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(palette.action)
                    .border(2.dp, palette.surface1, CircleShape)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(style.titleRes),
            color = ink,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Two rows of four squares of the board with the pieces on them as at the start of a game. */
@Composable
private fun ThemePreview(theme: BoardTheme) {
    val set = PieceSetState.current
    val shape = RoundedCornerShape(6.dp)
    val back = listOf(PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN)
    Column(modifier = Modifier.fillMaxWidth().clip(shape).boardSquares(theme, columns = 4, rows = 2).border(1.dp, PanelBorder, shape)) {
        for (row in 0..1) Row {
            back.forEach { type ->
                Box(modifier = Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                    PieceThumb(set.res(if (row == 0) type else PieceType.PAWN, PieceColor.BLACK), Modifier.fillMaxSize(set.fill))
                }
            }
        }
    }
}

/** Half-size pictures for the previews: a hundred full ones at once would be heavy for a small device. */
private val thumbs = android.util.LruCache<Int, ImageBitmap>(160)

@Composable
private fun PieceThumb(res: Int, modifier: Modifier) {
    val context = LocalContext.current
    val image by produceState(thumbs.get(res), res) {
        if (value == null) value = withContext(Dispatchers.IO) {
            val options = BitmapFactory.Options().apply { inScaled = false; inSampleSize = 2 }
            BitmapFactory.decodeResource(context.resources, res, options)?.asImageBitmap()?.also { thumbs.put(res, it) }
        }
    }
    val picture = image
    if (picture == null) Spacer(modifier) else Image(picture, contentDescription = null, modifier = modifier, filterQuality = FilterQuality.High)
}

/** A part of the chosen board behind the content: its picture, or plain squares in its colours. */
@Composable
private fun Modifier.boardSquares(theme: BoardTheme, columns: Int, rows: Int): Modifier {
    val texture = theme.texture?.let { ImageBitmap.imageResource(it) }
    return drawBehind {
        val cell = Size(size.width / columns, size.height / rows)
        if (texture != null) {
            val square = texture.width / 8
            drawImage(
                texture, srcSize = IntSize(square * columns, square * rows),
                dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Medium
            )
        } else {
            for (row in 0 until rows) for (col in 0 until columns) {
                drawRect(if ((row + col) % 2 == 0) theme.light else theme.dark, Offset(col * cell.width, row * cell.height), cell)
            }
        }
    }
}

/** Four pieces of the set on squares of the chosen board. */
@Composable
private fun PieceSetPreview(set: PieceSet, theme: BoardTheme) {
    val shape = RoundedCornerShape(6.dp)
    val pieces = listOf(
        PieceType.KING to PieceColor.WHITE,
        PieceType.QUEEN to PieceColor.BLACK,
        PieceType.KNIGHT to PieceColor.WHITE,
        PieceType.PAWN to PieceColor.BLACK
    )
    Row(modifier = Modifier.fillMaxWidth().clip(shape).boardSquares(theme, columns = pieces.size, rows = 1).border(1.dp, PanelBorder, shape)) {
        pieces.forEach { (type, color) ->
            Box(modifier = Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                PieceThumb(set.res(type, color), Modifier.fillMaxSize(set.fill))
            }
        }
    }
}

@Composable
private fun AppearanceToggle(
    icon: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            cc.skysparkle.matewave.ui.components.ButtonIcon(icon, size = 24.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = ink, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = cc.skysparkle.matewave.ui.theme.OnAccent,
                    checkedTrackColor = cc.skysparkle.matewave.ui.theme.ChessGreen
                )
            )
        }
    }
}
