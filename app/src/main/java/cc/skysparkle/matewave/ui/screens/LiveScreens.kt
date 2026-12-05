package cc.skysparkle.matewave.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.Board
import cc.skysparkle.matewave.engine.Move
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.lichess.BroadcastGame
import cc.skysparkle.matewave.lichess.BroadcastSummary
import cc.skysparkle.matewave.lichess.LichessApi
import cc.skysparkle.matewave.lichess.LichessPlayer
import cc.skysparkle.matewave.lichess.LichessSettings
import cc.skysparkle.matewave.lichess.LiveSelection
import cc.skysparkle.matewave.lichess.LiveViewModel
import cc.skysparkle.matewave.lichess.TvGame
import cc.skysparkle.matewave.ui.components.ChessBoardView
import cc.skysparkle.matewave.ui.components.GlassScaffold
import cc.skysparkle.matewave.ui.components.SectionCaption
import cc.skysparkle.matewave.ui.theme.ChessGreen
import cc.skysparkle.matewave.ui.theme.GlassShape
import cc.skysparkle.matewave.ui.theme.OnAccent
import cc.skysparkle.matewave.ui.theme.PanelBorder
import cc.skysparkle.matewave.ui.theme.Surface1
import cc.skysparkle.matewave.ui.theme.Surface2
import cc.skysparkle.matewave.ui.theme.ink
import kotlinx.coroutines.delay

private val LiveRed = Color(0xFFE5354A)

/**
 * Home screen block: the top Lichess TV game on a small live board, and the tournaments being
 * broadcast. Hidden when the feature is switched off in Settings.
 */
@Composable
fun LichessLiveSection(onWatch: () -> Unit, onOpenBroadcast: (BroadcastSummary) -> Unit) {
    val context = LocalContext.current
    if (!remember { LichessSettings.enabled(context) }) return
    val live: LiveViewModel = viewModel(key = "home-live")
    DisposableEffect(Unit) {
        live.watchTv(LichessApi.BEST_CHANNEL)
        onDispose { live.stopTv() }
    }
    LaunchedEffect(Unit) { live.loadBroadcasts() }
    val tv by live.tv.collectAsState()
    val broadcasts by live.broadcasts.collectAsState()

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(LiveRed))
        Spacer(Modifier.width(2.dp))
        Box(Modifier.weight(1f)) { SectionCaption(stringResource(R.string.live_now)) }
        Text(
            stringResource(R.string.live_watch_all),
            color = ChessGreen,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onWatch).padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GlassShape)
            .background(Surface1)
            .border(1.dp, PanelBorder, GlassShape)
            .clickable(onClick = onWatch)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.live_top_game),
                color = ink.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f)
            )
            LiveBadge()
        }
        val game = tv.game
        if (game == null) {
            LiveMessage(stringResource(if (tv.offline) R.string.live_offline else R.string.live_connecting))
        } else {
            TvBoard(game, compact = true)
        }
    }

    if (broadcasts.items.isNotEmpty()) {
        SectionCaption(stringResource(R.string.live_tournaments))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            broadcasts.items.forEach { item -> BroadcastCard(item) { onOpenBroadcast(item) } }
        }
    }
    Text(
        stringResource(R.string.live_source),
        color = ink.copy(alpha = 0.45f),
        style = MaterialTheme.typography.labelSmall
    )
}

/** Full screen Lichess TV with the channels to switch between. */
@Composable
fun WatchScreen(onBack: () -> Unit) {
    val live: LiveViewModel = viewModel(key = "watch-live")
    val tv by live.tv.collectAsState()
    DisposableEffect(Unit) {
        if (tv.game == null) live.watchTv(tv.channel)
        onDispose { live.stopTv() }
    }
    GlassScaffold(title = stringResource(R.string.live_tv_title), onBack = onBack) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LichessApi.TV_CHANNELS.forEach { channel ->
                val selected = channel == tv.channel
                Text(
                    stringResource(channelName(channel)),
                    color = if (selected) OnAccent else ink,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) ChessGreen else Surface2)
                        .clickable { live.watchTv(channel) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
        val game = tv.game
        if (game == null) {
            LiveMessage(stringResource(if (tv.offline) R.string.live_offline else R.string.live_connecting))
        } else {
            TvBoard(game, compact = false)
            if (game.sans.isNotEmpty()) {
                Text(
                    game.sans.joinToString("  "),
                    color = ink.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(stringResource(R.string.live_source), color = ink.copy(alpha = 0.45f), style = MaterialTheme.typography.labelSmall)
    }
}

/** One round of a broadcast: the selected game on a board and the list of all games below. */
@Composable
fun BroadcastScreen(onBack: () -> Unit) {
    val summary = LiveSelection.broadcast
    val live: LiveViewModel = viewModel(key = "broadcast-live")
    LaunchedEffect(summary) { summary?.let { live.openRound(it) } }
    val round by live.round.collectAsState()
    GlassScaffold(title = summary?.tourName ?: stringResource(R.string.live_tournaments), onBack = onBack) {
        if (summary != null && summary.roundName.isNotEmpty()) {
            Text(summary.roundName, color = ink.copy(alpha = 0.65f), style = MaterialTheme.typography.titleSmall)
        }
        val selected = round.selected
        when {
            selected != null -> {
                PlayerLine(selected.black, clockSeconds = selected.blackClockMillis?.let { (it / 1000).toInt() }, ticking = false)
                LiveBoard(
                    board = remember(selected.fen) { LiveViewModel.boardOf(selected.fen, selected.lastMoveUci) },
                    lastMove = selected.lastMoveUci?.let { runCatching { Move.fromUci(it) }.getOrNull() },
                    flipped = false,
                    modifier = Modifier.fillMaxWidth()
                )
                PlayerLine(selected.white, clockSeconds = selected.whiteClockMillis?.let { (it / 1000).toInt() }, ticking = false)
            }
            round.loaded -> LiveMessage(stringResource(if (round.offline) R.string.live_offline else R.string.live_no_games))
            else -> LiveMessage(stringResource(R.string.live_connecting))
        }
        round.games.forEach { game ->
            RoundGameRow(game, selected = game.id == selected?.id) { live.selectGame(game.id) }
        }
        Text(stringResource(R.string.live_source), color = ink.copy(alpha = 0.45f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun TvBoard(game: TvGame, compact: Boolean) {
    val bottomIsBlack = game.blackAtBottom
    val top = if (bottomIsBlack) game.white else game.black
    val bottom = if (bottomIsBlack) game.black else game.white
    val topColor = if (bottomIsBlack) PieceColor.WHITE else PieceColor.BLACK
    val toMove = game.board.sideToMove
    PlayerLine(
        top,
        clockSeconds = if (topColor == PieceColor.WHITE) game.whiteSeconds else game.blackSeconds,
        ticking = toMove == topColor,
        moveKey = game.board
    )
    LiveBoard(game.board, game.lastMove, flipped = bottomIsBlack, modifier = Modifier.fillMaxWidth(), compact = compact)
    PlayerLine(
        bottom,
        clockSeconds = if (topColor == PieceColor.WHITE) game.blackSeconds else game.whiteSeconds,
        ticking = toMove != topColor,
        moveKey = game.board
    )
}

@Composable
private fun LiveBoard(board: Board, lastMove: Move?, flipped: Boolean, modifier: Modifier = Modifier, compact: Boolean = false) {
    Box(modifier = modifier.aspectRatio(1f)) {
        ChessBoardView(
            board = board,
            selectedSquare = null,
            legalTargets = emptyList(),
            kingInCheckSquare = null,
            flipped = flipped,
            onSquareClick = {},
            modifier = Modifier.fillMaxWidth(),
            lastMove = lastMove,
            interactionEnabled = false,
            highlightLastMove = true,
            coordinates = if (compact) false else null
        )
    }
}

/** Name, title and rating, with a clock that runs down for the side to move. */
@Composable
private fun PlayerLine(player: LichessPlayer, clockSeconds: Int?, ticking: Boolean, moveKey: Any? = null) {
    var shown by remember(clockSeconds, moveKey) { mutableIntStateOf(clockSeconds ?: -1) }
    LaunchedEffect(clockSeconds, moveKey, ticking) {
        while (ticking && shown > 0) {
            delay(1_000)
            shown -= 1
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        if (player.title != null) {
            Text(
                player.title,
                color = Color(0xFFF0A64A),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            player.name,
            color = ink,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (player.rating != null) {
            Spacer(Modifier.width(6.dp))
            Text("${player.rating}", color = ink.copy(alpha = 0.55f), style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.weight(1f))
        if (shown >= 0) {
            Text(
                "%d:%02d".format(shown / 60, shown % 60),
                color = if (ticking) OnAccent else ink,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (ticking) ChessGreen else Surface2)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun BroadcastCard(item: BroadcastSummary, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(230.dp)
            .heightIn(min = 132.dp)
            .clip(GlassShape)
            .background(Surface1)
            .border(1.dp, PanelBorder, GlassShape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.ongoing) {
                LiveBadge()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                item.roundName,
                color = ink.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.weight(1f, fill = false))
        Text(
            item.tourName,
            color = ink,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (!item.ongoing) {
            val startsAt = item.startsAt
            if (startsAt != null && startsAt > System.currentTimeMillis()) {
                val hours = ((startsAt - System.currentTimeMillis()) / 3_600_000L).toInt()
                Text(
                    if (hours < 1) stringResource(R.string.live_starts_soon) else stringResource(R.string.live_starts_in_hours, hours),
                    color = ChessGreen,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun RoundGameRow(game: BroadcastGame, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) ChessGreen.copy(alpha = 0.18f) else Surface1)
            .border(1.dp, if (selected) ChessGreen.copy(alpha = 0.7f) else PanelBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(game.white.name, color = ink, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(game.black.name, color = ink.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (game.status == "*") LiveBadge()
        else Text(game.status, color = ink, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun LiveBadge() {
    Text(
        stringResource(R.string.live_badge),
        color = Color.White,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.clip(RoundedCornerShape(50)).background(LiveRed).padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun LiveMessage(text: String) {
    Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
        Text(text, color = ink.copy(alpha = 0.6f), style = MaterialTheme.typography.bodyMedium)
    }
}

private fun channelName(channel: String): Int = when (channel) {
    "bullet" -> R.string.time_cat_bullet
    "blitz" -> R.string.time_cat_blitz
    "rapid" -> R.string.time_cat_rapid
    "classical" -> R.string.time_cat_classical
    "chess960" -> R.string.live_channel_960
    else -> R.string.live_channel_top
}
