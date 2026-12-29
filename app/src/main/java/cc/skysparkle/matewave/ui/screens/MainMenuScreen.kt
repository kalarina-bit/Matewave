package cc.skysparkle.matewave.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.engine.PieceColor
import cc.skysparkle.matewave.engine.PieceType
import cc.skysparkle.matewave.settings.PieceSetState
import cc.skysparkle.matewave.stats.Stats
import cc.skysparkle.matewave.training.MistakeBook
import cc.skysparkle.matewave.ui.components.AppBottomBar
import cc.skysparkle.matewave.ui.components.AppDialog
import cc.skysparkle.matewave.ui.components.AppIcon
import cc.skysparkle.matewave.ui.components.BottomTab
import cc.skysparkle.matewave.ui.components.DialogAction
import cc.skysparkle.matewave.ui.components.DialogText
import cc.skysparkle.matewave.ui.components.GlassButton
import cc.skysparkle.matewave.ui.components.ListDivider
import cc.skysparkle.matewave.ui.components.ListGroup
import cc.skysparkle.matewave.ui.components.ListRow
import cc.skysparkle.matewave.ui.components.horizontalSafePadding
import cc.skysparkle.matewave.ui.theme.AppThemeState
import cc.skysparkle.matewave.ui.theme.ChessGreen
import cc.skysparkle.matewave.ui.theme.HeroTextStyle
import cc.skysparkle.matewave.ui.theme.Lime
import cc.skysparkle.matewave.ui.theme.OnAccent
import cc.skysparkle.matewave.ui.theme.Surface1
import cc.skysparkle.matewave.ui.theme.Surface2
import cc.skysparkle.matewave.ui.theme.TabletMaxContentWidth
import cc.skysparkle.matewave.ui.theme.ink
import cc.skysparkle.matewave.viewmodel.GameViewModel
import cc.skysparkle.matewave.viewmodel.ResumeInfo
import kotlin.math.roundToInt

@Composable
fun MainMenuScreen(
    viewModel: GameViewModel,
    studyViewModel: cc.skysparkle.matewave.viewmodel.OpeningStudyViewModel,
    onContinueGame: () -> Unit,
    onVsAiClick: () -> Unit,
    onPuzzlesClick: () -> Unit,
    onStudyClick: () -> Unit,
    onVsPlayerClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAccountClick: () -> Unit,
    onFriendsClick: () -> Unit,
    onWatchLive: () -> Unit,
    onLichessClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onMistakesClick: () -> Unit = {},
    onClockClick: () -> Unit = {},
    onOpenBroadcast: (cc.skysparkle.matewave.lichess.BroadcastSummary) -> Unit
) {
    val context = LocalContext.current
    val resumable by viewModel.resumable.collectAsState()
    val profile = remember { cc.skysparkle.matewave.data.ProfileStore.get() }
    LaunchedEffect(Unit) {
        studyViewModel.init(context)
        MistakeBook.load(context)
    }

    var showRatingGate by remember { mutableStateOf(false) }

    val config = androidx.compose.ui.platform.LocalConfiguration.current
    // A tablet held wide: tabs on the left, the board three squares wide, and beside it the rest.
    val wide = cc.skysparkle.matewave.ui.components.isWide()
    val board: @Composable () -> Unit = {
        ModeBoard(
            studyViewModel = studyViewModel,
            columns = if (wide) 3 else 2,
            onVsAi = { if (profile.levelChosen) onVsAiClick() else showRatingGate = true },
            onVsPlayer = { if (profile.levelChosen) onVsPlayerClick() else showRatingGate = true },
            onPuzzles = onPuzzlesClick,
            onStudy = onStudyClick,
            onHistory = onHistoryClick,
            onLichess = onLichessClick
        )
    }
    val extras: @Composable () -> Unit = {
        val mistakes by MistakeBook.entries.collectAsState()
        ListGroup {
            ListRow(
                title = stringResource(R.string.mistakes_title),
                subtitle = if (mistakes.isEmpty()) stringResource(R.string.mistakes_menu_empty)
                else stringResource(R.string.mistakes_menu, mistakes.size),
                icon = R.drawable.ic_review,
                iconTint = if (mistakes.isEmpty()) ink else Lime,
                chevron = true,
                onClick = onMistakesClick
            )
            ListDivider()
            ListRow(
                title = stringResource(R.string.clock_title),
                subtitle = stringResource(R.string.clock_menu),
                icon = R.drawable.ic_timer,
                chevron = true,
                onClick = onClockClick
            )
        }
    }
    val tabs: @Composable () -> Unit = {
        AppBottomBar(
            current = BottomTab.HOME,
            onHomeClick = { },
            onFriendsClick = onFriendsClick,
            onSettingsClick = onSettingsClick,
            onAccountClick = onAccountClick,
            accountAvatarBase64 = profile.avatarBase64
        )
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // The picture runs under the status bar and fades into the table.
        HeroPicture(
            height = if (config.screenHeightDp < 640) 230.dp else 300.dp,
            // Beside the live games only the left column has the picture
            modifier = if (wide) Modifier.align(Alignment.TopStart).fillMaxWidth(0.62f) else Modifier.fillMaxWidth(),
            fadeEnd = wide
        )
        if (wide) {
            Row(modifier = Modifier.horizontalSafePadding().fillMaxSize()) {
                tabs()
                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
                ) {
                    // As wide as two rows of squares and the heading fit into the height
                    val boardWidth = ((config.screenHeightDp - 190) * 1.5f).coerceIn(480f, 860f).dp
                    Column(modifier = Modifier.weight(1.62f, fill = false).widthIn(max = boardWidth).fillMaxHeight()) {
                        TopRow(onAccountClick, start = 0.dp)
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Hero(compact = config.screenHeightDp < 720)
                            resumable?.let { ContinueStrip(it, onContinueGame) }
                            board()
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f, fill = false).widthIn(max = 480.dp).fillMaxHeight().verticalScroll(rememberScrollState())
                            .statusBarsPadding().navigationBarsPadding().padding(top = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        extras()
                        LichessLiveSection(onWatch = onWatchLive, onOpenBroadcast = onOpenBroadcast)
                    }
                }
            }
        } else {
            Column(modifier = Modifier.horizontalSafePadding().widthIn(max = TabletMaxContentWidth).fillMaxSize()) {
                TopRow(onAccountClick)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Hero(compact = config.screenHeightDp < 640)
                    resumable?.let { ContinueStrip(it, onContinueGame) }
                    board()
                    extras()
                    LichessLiveSection(onWatch = onWatchLive, onOpenBroadcast = onOpenBroadcast)
                    Spacer(Modifier.height(4.dp))
                }
                Box(modifier = Modifier.navigationBarsPadding()) { tabs() }
            }
        }
    }

    if (showRatingGate) {
        RatingGateDialog(
            onOpenAccount = { showRatingGate = false; onAccountClick() },
            onDismiss = { showRatingGate = false }
        )
    }
}

/** The board by lamplight behind the heading; it dissolves into the background below and to the left. */
@Composable
private fun HeroPicture(height: Dp, modifier: Modifier, fadeEnd: Boolean) {
    val table = cc.skysparkle.matewave.ui.theme.AppBackground
    val wooden = AppThemeState.palette.wooden
    Image(
        painterResource(R.drawable.hero_board),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopEnd,
        colorFilter = if (wooden) null else FadedPhoto,
        modifier = modifier
            .height(height)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.35f), 0.55f to Color.Black),
                    blendMode = BlendMode.DstIn
                )
                if (fadeEnd) drawRect(Brush.horizontalGradient(0.7f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                drawRect(
                    Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.75f), 0.35f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn
                )
            }
            .background(table)
    )
}

private val FadedPhoto = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.25f) })

@Composable
private fun TopRow(onAccountClick: () -> Unit, start: Dp = 16.dp) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, start = start, end = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.logo_knight),
            contentDescription = null,
            modifier = Modifier.size(width = 24.dp, height = 32.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text("Matewave", color = ink, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp), maxLines = 1)
        Spacer(Modifier.weight(1f))
        // The Lichess rating, once signed in; a tap opens the account.
        val chipUser by cc.skysparkle.matewave.lichess.LichessAccount.user.collectAsState()
        val chipName by cc.skysparkle.matewave.lichess.LichessAccount.username.collectAsState()
        val chipRating = chipUser?.mainRating()?.rating
            ?: cc.skysparkle.matewave.data.LichessProfileCache.read(context)?.rating
        if (chipName != null && chipRating != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Surface2)
                    .clickable(onClick = onAccountClick)
                    .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(R.drawable.ic_rating, size = 18.dp, tint = Lime)
                Spacer(Modifier.width(6.dp))
                Text("$chipRating", color = ink, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun Hero(compact: Boolean) {
    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..11 -> stringResource(R.string.greeting_morning)
        in 12..17 -> stringResource(R.string.greeting_afternoon)
        in 18..22 -> stringResource(R.string.greeting_evening)
        else -> stringResource(R.string.greeting_night)
    }
    Column(modifier = Modifier.fillMaxWidth(0.62f).padding(top = if (compact) 8.dp else 40.dp, bottom = if (compact) 8.dp else 28.dp)) {
        Text(greeting, color = ink.copy(alpha = 0.78f), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.home_hero), color = ink, style = HeroTextStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** One square of the home board: a mode, the piece that stands for it and what is new there. */
private class ModeSquare(val title: String, val subtitle: String, val piece: PieceType, val waiting: Boolean = false, val onClick: () -> Unit)

/** The modes stand on a real board: a dark piece on light wood, a light one on dark. */
@Composable
private fun ModeBoard(
    studyViewModel: cc.skysparkle.matewave.viewmodel.OpeningStudyViewModel,
    columns: Int,
    onVsAi: () -> Unit,
    onVsPlayer: () -> Unit,
    onPuzzles: () -> Unit,
    onStudy: () -> Unit,
    onHistory: () -> Unit,
    onLichess: () -> Unit
) {
    val study by studyViewModel.overview.collectAsState()
    val lichessName by cc.skysparkle.matewave.lichess.LichessAccount.username.collectAsState()
    val challenges by cc.skysparkle.matewave.lichess.LichessAccount.challenges.collectAsState()
    val ongoingLichess by cc.skysparkle.matewave.lichess.LichessAccount.ongoing.collectAsState()
    val history by cc.skysparkle.matewave.data.GameHistory.entries.collectAsState()
    val waiting = challenges.count { it.incoming } + ongoingLichess.count { it.isMyTurn }
    val due = study.dueCards > 0

    val squares = listOf(
        ModeSquare(stringResource(R.string.mode_ai_title), stringResource(R.string.mode_ai_subtitle), PieceType.KING, onClick = onVsAi),
        ModeSquare(stringResource(R.string.mode_online_title), stringResource(R.string.mode_online_subtitle), PieceType.KNIGHT, onClick = onVsPlayer),
        ModeSquare(
            stringResource(R.string.home_puzzles),
            stringResource(R.string.puzzle_solved_count, Stats.solvedPuzzles().size),
            PieceType.QUEEN, onClick = onPuzzles
        ),
        ModeSquare(
            stringResource(if (due) R.string.study_review_title else R.string.learn_title),
            if (due) stringResource(R.string.study_review_summary, study.dueCards, study.dueCourses) else stringResource(R.string.learn_menu_subtitle),
            PieceType.PAWN, waiting = due, onClick = onStudy
        ),
        ModeSquare(
            "Lichess",
            when {
                lichessName == null -> stringResource(R.string.home_lichess_sign_in)
                waiting > 0 -> stringResource(R.string.home_lichess_waiting, waiting)
                else -> stringResource(R.string.home_lichess_play)
            },
            PieceType.BISHOP, waiting = waiting > 0, onClick = onLichess
        ),
        ModeSquare(
            stringResource(R.string.history_title), stringResource(R.string.home_history_count, history.size),
            PieceType.ROOK, onClick = onHistory
        )
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(3.dp, if (AppThemeState.palette.wooden) BoardEdge else Surface2, RoundedCornerShape(10.dp))
            .padding(3.dp)
    ) {
        squares.chunked(columns).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth()) {
                pair.forEachIndexed { col, square -> ModeTile(square, row, col, Modifier.weight(1f)) }
            }
        }
    }
}

private val BoardEdge = Color(0xFF3B2314)

@Composable
private fun ModeTile(square: ModeSquare, row: Int, col: Int, modifier: Modifier) {
    val light = (row + col) % 2 == 0
    val wooden = AppThemeState.palette.wooden
    // In the coloured styles the squares are plain, in the accent and the panel colour
    val text = when {
        light && wooden -> Color(0xFF2A170B)
        light -> OnAccent
        wooden -> Color(0xFFFFEFD8)
        else -> ink
    }
    val wood = if (wooden) ImageBitmap.imageResource(R.drawable.menu_squares) else null
    val fill = if (light) ChessGreen else Surface1
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clipToBounds()
            .drawBehind {
                if (wood == null) drawRect(fill)
                else {
                    val side = wood.width / 2
                    // The picture is two squares wide and three high; the third column takes its last row
                    val x = if (col < 2) col else row % 2
                    val y = if (col < 2) row else 2
                    drawImage(
                        wood,
                        srcOffset = IntOffset(x * side, y * side), srcSize = IntSize(side, side),
                        dstSize = IntSize(size.width.roundToInt() + 1, size.height.roundToInt() + 1),
                        filterQuality = FilterQuality.High
                    )
                    // Dark wood a little deeper, so the light letters read well on it
                    if (!light) drawRect(Color(0x4D1A0C05))
                }
            }
            .clickable(onClick = square.onClick)
    ) {
        Image(
            painterResource(PieceSetState.current.res(square.piece, if (light) PieceColor.BLACK else PieceColor.WHITE)),
            contentDescription = null,
            modifier = Modifier.align(Alignment.BottomEnd).fillMaxSize(0.56f).padding(end = 2.dp, bottom = 5.dp)
        )
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    square.title,
                    color = text,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp, lineHeight = 23.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (square.waiting) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFD8492C)))
                }
            }
            Text(
                square.subtitle,
                color = text.copy(alpha = 0.82f),
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp).fillMaxWidth(0.74f)
            )
        }
    }
}

/** An unfinished game, against the AI or on one phone: move number, whose turn and the clock. */
@Composable
private fun ContinueStrip(info: ResumeInfo, onClick: () -> Unit) {
    val turn = stringResource(
        when {
            info.local && info.myTurn -> R.string.home_white_move
            info.local -> R.string.home_black_move
            info.myTurn -> R.string.home_your_move
            else -> R.string.home_ai_move
        }
    )
    val clock = info.myMillis?.let { ms ->
        val s = ms.coerceAtLeast(0) / 1000
        "%d:%02d".format(s / 60, s % 60)
    }
    val details = stringResource(R.string.home_continue_details, info.moveNumber, turn) + (clock?.let { " · $it" } ?: "")
    GlassButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        AppIcon(R.drawable.ic_play, size = 24.dp, tint = OnAccent)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(if (info.local) R.string.continue_local_title else R.string.continue_game_title),
                color = OnAccent, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(details, color = OnAccent.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Games, wins and streak, as three equal tiles. */
@Composable
internal fun StatTiles(lichess: cc.skysparkle.matewave.lichess.LichessUser? = null) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (lichess != null) {
            // Signed in: the counts of all games on Lichess.
            StatTile(R.drawable.ic_play, stringResource(R.string.stat_games), "${lichess.gamesAll}", Modifier.weight(1f))
            StatTile(R.drawable.ic_trophy, stringResource(R.string.stat_wins), "${lichess.wins}", Modifier.weight(1f))
            StatTile(R.drawable.ic_draw, stringResource(R.string.lichess_result_draw), "${lichess.draws}", Modifier.weight(1f))
        } else {
            StatTile(R.drawable.ic_play, stringResource(R.string.stat_games), "${Stats.gamesPlayed()}", Modifier.weight(1f))
            StatTile(R.drawable.ic_trophy, stringResource(R.string.stat_wins), "${Stats.wins()}", Modifier.weight(1f))
            StatTile(R.drawable.ic_speed, stringResource(R.string.stat_streak), "${Stats.streak()}", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(iconRes: Int, label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Surface2)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(iconRes, size = 18.dp, tint = ChessGreen)
        Spacer(Modifier.height(6.dp))
        Text(label, color = ink.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = ink, style = MaterialTheme.typography.titleMedium, maxLines = 1)
    }
}

@Composable
private fun RatingGateDialog(onOpenAccount: () -> Unit, onDismiss: () -> Unit) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.rating_gate_title),
        actions = {
            DialogAction(stringResource(R.string.account_cancel), onDismiss, color = ink.copy(alpha = 0.75f))
            DialogAction(stringResource(R.string.rating_gate_open), onOpenAccount)
        }
    ) {
        DialogText(stringResource(R.string.rating_gate_text))
    }
}

