package cc.skysparkle.matewave.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.clock.TimeControl
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.training.TableClockState
import cc.skysparkle.matewave.training.TableClockViewModel
import cc.skysparkle.matewave.ui.components.AppDialog
import cc.skysparkle.matewave.ui.components.AppIcon
import cc.skysparkle.matewave.ui.components.DialogAction
import cc.skysparkle.matewave.ui.components.TimeControlGrid
import cc.skysparkle.matewave.ui.components.isLandscape
import cc.skysparkle.matewave.ui.theme.Bad
import cc.skysparkle.matewave.ui.theme.DisplayFont
import cc.skysparkle.matewave.ui.theme.Lime
import cc.skysparkle.matewave.ui.theme.OnAccent
import cc.skysparkle.matewave.ui.theme.Surface1
import cc.skysparkle.matewave.ui.theme.Surface2
import cc.skysparkle.matewave.ui.theme.ink

/**
 * A chess clock for a real board. The phone lies between the players: each half is a button,
 * the far one turned around, and pressing it starts the other side's time.
 */
@Composable
fun TableClockScreen(viewModel: TableClockViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var pickTime by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<(() -> Unit)?>(null) }
    val running = state.started && !state.over

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // A game in progress is not lost to a stray tap
    fun guarded(action: () -> Unit) {
        if (running) confirm = action else action()
    }
    androidx.activity.compose.BackHandler { guarded(onBack) }

    val controls: @Composable (Modifier) -> Unit = { modifier ->
        ClockControls(
            modifier, state,
            onBack = { guarded(onBack) },
            onTime = { guarded { pickTime = true } },
            onPause = viewModel::togglePause,
            onRestart = { guarded(viewModel::restart) }
        )
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
        if (isLandscape()) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClockHalf(state, PieceColor.BLACK, turned = false, Modifier.weight(1f).fillMaxHeight()) { viewModel.press(PieceColor.BLACK) }
                controls(Modifier.fillMaxHeight())
                ClockHalf(state, PieceColor.WHITE, turned = false, Modifier.weight(1f).fillMaxHeight()) { viewModel.press(PieceColor.WHITE) }
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ClockHalf(state, PieceColor.BLACK, turned = true, Modifier.weight(1f).fillMaxWidth()) { viewModel.press(PieceColor.BLACK) }
                controls(Modifier.fillMaxWidth())
                ClockHalf(state, PieceColor.WHITE, turned = false, Modifier.weight(1f).fillMaxWidth()) { viewModel.press(PieceColor.WHITE) }
            }
        }
    }

    if (pickTime) {
        AppDialog(
            onDismissRequest = { pickTime = false },
            title = stringResource(R.string.time_control_label),
            actions = { DialogAction(stringResource(R.string.account_cancel), { pickTime = false }, color = ink.copy(alpha = 0.75f)) }
        ) {
            TimeControlGrid(state.timeControl) {
                viewModel.set(it)
                pickTime = false
            }
        }
    }
    confirm?.let { action ->
        AppDialog(
            onDismissRequest = { confirm = null },
            title = stringResource(R.string.clock_stop_title),
            actions = {
                DialogAction(stringResource(R.string.account_cancel), { confirm = null }, color = ink.copy(alpha = 0.75f))
                DialogAction(stringResource(R.string.clock_stop), { confirm = null; action() })
            }
        ) {
            cc.skysparkle.matewave.ui.components.DialogText(stringResource(R.string.clock_stop_text))
        }
    }
}

@Composable
private fun ClockHalf(state: TableClockState, side: PieceColor, turned: Boolean, modifier: Modifier, onPress: () -> Unit) {
    val mine = state.turn == side && !state.over
    val flagged = state.clock.flagged == side
    val millis = if (side == PieceColor.WHITE) state.clock.whiteMillis else state.clock.blackMillis
    val low = millis < 20_000 && state.timeControl != TimeControl.NO_LIMIT
    val face by animateColorAsState(
        when {
            flagged -> Bad
            mine && low -> Bad
            mine -> Lime
            else -> Surface1
        },
        label = "clockFace"
    )
    val onFace = if (mine || flagged) OnAccent else ink.copy(alpha = if (state.started) 0.55f else 0.9f)
    val name = stringResource(if (side == PieceColor.WHITE) R.string.color_white else R.string.color_black)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(face)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !state.over && !state.paused && (state.turn == null || state.turn == side),
                onClickLabel = name,
                onClick = onPress
            )
            .rotate(if (turned) 180f else 0f),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(name, color = onFace, style = MaterialTheme.typography.titleMedium)
            Text(
                clockText(millis, state.timeControl),
                color = onFace,
                maxLines = 1,
                style = TextStyle(
                    fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 88.sp, lineHeight = 96.sp,
                    letterSpacing = (-2).sp, fontFeatureSettings = "tnum"
                )
            )
            val moves = if (side == PieceColor.WHITE) state.whiteMoves else state.blackMoves
            Text(
                when {
                    flagged -> stringResource(R.string.clock_flag)
                    !state.started && side == PieceColor.BLACK -> stringResource(R.string.clock_start_hint)
                    state.paused && mine -> stringResource(R.string.clock_paused)
                    else -> stringResource(R.string.clock_moves, moves)
                },
                color = onFace.copy(alpha = onFace.alpha * 0.8f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/** Minutes and seconds, rounded up, so the clock shows 0:00 only when the time is over. */
internal fun clockText(millis: Long, timeControl: TimeControl): String {
    if (timeControl == TimeControl.NO_LIMIT) return "∞"
    val seconds = (millis + 999) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun ClockControls(
    modifier: Modifier,
    state: TableClockState,
    onBack: () -> Unit,
    onTime: () -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit
) {
    val items: @Composable () -> Unit = {
        ClockButton(R.drawable.ic_arrow_back, R.string.back, onClick = onBack)
        ClockButton(R.drawable.ic_timer, R.string.time_control_label, onClick = onTime)
        ClockButton(
            if (state.paused) R.drawable.ic_play else R.drawable.ic_pause,
            if (state.paused) R.string.clock_resume else R.string.clock_pause,
            enabled = state.started && !state.over,
            onClick = onPause
        )
        ClockButton(R.drawable.ic_restart, R.string.clock_restart, enabled = state.started, onClick = onRestart)
    }
    if (isLandscape()) {
        Column(modifier, verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) { items() }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) { items() }
    }
}

@Composable
private fun ClockButton(icon: Int, label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Surface2.copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(icon, size = 24.dp, tint = if (enabled) ink else ink.copy(alpha = 0.35f), contentDescription = stringResource(label))
    }
}
