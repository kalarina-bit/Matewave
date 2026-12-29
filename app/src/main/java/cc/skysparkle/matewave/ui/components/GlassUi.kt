package cc.skysparkle.matewave.ui.components

import cc.skysparkle.matewave.ui.theme.ink

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import cc.skysparkle.matewave.ui.theme.BlockShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.ui.theme.ChessGreen
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.style.TextOverflow
import cc.skysparkle.matewave.ui.theme.Lime
import cc.skysparkle.matewave.ui.theme.OnAccent
import cc.skysparkle.matewave.ui.theme.Surface2
import cc.skysparkle.matewave.ui.theme.GlassShape
import cc.skysparkle.matewave.ui.theme.PanelBorder
import cc.skysparkle.matewave.ui.theme.TabletMaxContentWidth
import cc.skysparkle.matewave.ui.theme.glass
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.min
import cc.skysparkle.matewave.ui.theme.WideMaxContentWidth
import androidx.compose.ui.unit.coerceIn

/** Content width of board screens on a tablet held upright. */
private val TabletBoardMaxWidth = 840.dp

/** Landscape: a phone on its side or a tablet held wide. Board screens then put the board on the left. */
@Composable
@ReadOnlyComposable
fun isLandscape(): Boolean {
    val config = LocalConfiguration.current
    return config.screenWidthDp > config.screenHeightDp
}

/**
 * Wide enough for two columns: a tablet held wide, a big tablet, a large phone on its side.
 * The tabs then stand on the left as a rail and leave the whole height to the content.
 */
@Composable
@ReadOnlyComposable
fun isWide(): Boolean = LocalConfiguration.current.screenWidthDp >= 840

/** Beside the board there is room for a list of moves between the two players. */
@Composable
@ReadOnlyComposable
fun hasMoveTable(): Boolean = isLandscape() && LocalConfiguration.current.screenHeightDp >= 480

/** Side insets in landscape: the camera cutout and a 3-button navigation bar sit on the left or right. */
@Composable
fun Modifier.horizontalSafePadding(): Modifier =
    windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Horizontal))

@Composable
private fun ScaffoldTopBar(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    titleContent: (@Composable RowScope.() -> Unit)?,
    /** In the panel beside the board: the insets are already taken care of. */
    inPanel: Boolean = false
) {
    Row(
        modifier = if (inPanel) Modifier.fillMaxWidth().padding(bottom = 8.dp)
        else Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                AppIcon(
                    R.drawable.ic_arrow_back,
                    size = 24.dp,
                    tint = ink,
                    contentDescription = stringResource(R.string.back)
                )
            }
        } else {
            Spacer(Modifier.width(if (inPanel) 0.dp else 16.dp))
        }
        if (titleContent != null) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = titleContent)
        } else {
            Text(
                title,
                color = ink,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        actions()
    }
}

/**
 * A screen with a title and scrolling content. On a wide screen [side] stands beside [content] as
 * a second column with its own scrolling; elsewhere it simply follows below.
 */
@Composable
fun GlassScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null,
    /** [bottomBar] holds the tabs: on a wide screen they move to the left edge. */
    tabs: Boolean = false,
    /** Replaces the plain title, e.g. with the opening name and its status badge. */
    titleContent: (@Composable RowScope.() -> Unit)? = null,
    /** Lets the caller scroll the content, e.g. to the current tile of the learning path. */
    scrollState: ScrollState? = null,
    /** How wide the content may get on a tablet. */
    maxContentWidth: Dp = TabletMaxContentWidth,
    side: (@Composable ColumnScope.() -> Unit)? = null,
    /** Scrolling of [side] once it is a column of its own. */
    sideScrollState: ScrollState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val wide = isWide()
    val columns = wide && side != null
    val rail = wide && tabs && bottomBar != null
    Row(modifier = Modifier.fillMaxSize().horizontalSafePadding()) {
        if (rail) bottomBar?.invoke()
        Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = if (columns) WideMaxContentWidth else maxContentWidth).fillMaxSize()) {
                ScaffoldTopBar(title, onBack, actions, titleContent)

                val mainScroll = scrollState ?: rememberScrollState()
                val aboveNavigation = bottomBar == null || rail

                if (columns) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        ScrollColumn(mainScroll, aboveNavigation, Modifier.weight(1f).fillMaxHeight(), content)
                        ScrollColumn(sideScrollState ?: rememberScrollState(), aboveNavigation, Modifier.weight(1f).fillMaxHeight()) { side?.invoke(this) }
                    }
                } else {
                    ScrollColumn(mainScroll, aboveNavigation, Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp)) {
                        content()
                        side?.invoke(this)
                    }
                }

                if (bottomBar != null && !rail) {
                    Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                        // One button does not need the width of two columns
                        Box(modifier = if (columns) Modifier.widthIn(max = TabletMaxContentWidth) else Modifier) { bottomBar() }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollColumn(state: ScrollState, aboveNavigation: Boolean, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .verticalScroll(state)
            .then(if (aboveNavigation) Modifier.navigationBarsPadding() else Modifier)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

/**
 * A screen with a chess board. Portrait: [above], the board and [below] in one scrolling column.
 * Landscape: the board on the left takes the whole height of the screen; the title, [above] and
 * [below] stand in a panel on the right. [board] gets the modifier that sizes it.
 */
@Composable
fun BoardScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    titleContent: (@Composable RowScope.() -> Unit)? = null,
    above: @Composable ColumnScope.() -> Unit = {},
    board: (@Composable (Modifier) -> Unit)?,
    /** Fills the height between [above] and [below] in the panel, where [hasMoveTable] says there is room. */
    moveTable: (@Composable (Modifier) -> Unit)? = null,
    below: @Composable ColumnScope.() -> Unit = {}
) {
    if (!isLandscape()) {
        val config = LocalConfiguration.current
        // A tablet held upright gets a wider column and a bigger board, which still leaves room
        // above and below it for the players and the controls.
        val tablet = config.screenWidthDp >= 600
        val boardMax = (config.screenHeightDp * 0.58f).dp
        GlassScaffold(
            title = title,
            onBack = onBack,
            actions = actions,
            titleContent = titleContent,
            maxContentWidth = if (tablet) TabletBoardMaxWidth else TabletMaxContentWidth
        ) {
            above()
            if (board != null) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    board(if (tablet) Modifier.size(min(maxWidth, boardMax)) else Modifier)
                }
            }
            below()
        }
        return
    }
    val table = if (hasMoveTable()) moveTable else null
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .horizontalSafePadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val gap = 20.dp
        val panelMin = (maxWidth * 0.34f).coerceIn(280.dp, 460.dp)
        val side = if (board == null) 0.dp else min(maxHeight, maxWidth - panelMin - gap)
        val panel = if (board == null) min(maxWidth, TabletMaxContentWidth) else min(maxWidth - side - gap, 520.dp)
        Row(modifier = Modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            board?.invoke(Modifier.size(side))
            Column(modifier = Modifier.width(panel).fillMaxHeight()) {
                ScaffoldTopBar(title, onBack, actions, titleContent, inPanel = true)
                if (table != null) {
                    Column(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        above()
                        table(Modifier.fillMaxWidth().weight(1f))
                        below()
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        above()
                        below()
                    }
                }
            }
        }
    }
}

/** How thick a button block looks; pressed, it sinks by most of it. */
private val BlockDepth = 4.dp

/**
 * A button is a block of wood lying on the table: a flat top, a darker side below it, and it
 * goes down under the finger.
 */
@Composable
private fun Block(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    face: Color,
    side: Color,
    textColor: Color,
    outline: Color?,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed) BlockDepth - 1.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = 1400f), label = "sink")
    CompositionLocalProvider(LocalContentColor provides textColor) {
        Row(
            modifier = modifier
                .alpha(if (enabled) 1f else 0.4f)
                .clip(BlockShape)
                .drawBehind {
                    val radius = CornerRadius(12.dp.toPx())
                    val top = Size(size.width, size.height - BlockDepth.toPx())
                    drawRoundRect(side, cornerRadius = radius)
                    drawRoundRect(face, topLeft = Offset(0f, sink.toPx()), size = top, cornerRadius = radius)
                    if (outline != null) {
                        val line = 1.dp.toPx()
                        drawRoundRect(
                            outline, Offset(line / 2, sink.toPx() + line / 2), Size(top.width - line, top.height - line),
                            radius, Stroke(line)
                        )
                    }
                }
                .then(
                    if (enabled) Modifier.clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        onClick = onClick
                    ) else Modifier
                )
                .padding(bottom = BlockDepth)
                .offset { IntOffset(0, sink.roundToPx()) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/** The main action of a screen. */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) = Block(onClick, modifier, enabled, Lime, lerp(Lime, OnAccent, 0.42f), OnAccent, null, content)

@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) = Block(onClick, modifier, enabled, Surface2, lerp(Surface2, Color.Black, 0.45f), ink, PanelBorder, content)

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .glass()
            .border(1.dp, PanelBorder, GlassShape)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun GlassProgress(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CircularProgressIndicator(color = ChessGreen, modifier = Modifier.padding(2.dp))
        Text(text, color = ink, style = MaterialTheme.typography.bodyMedium)
    }
}
