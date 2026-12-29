package cc.skysparkle.matewave.ui.components

import cc.skysparkle.matewave.ui.theme.ink

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.ui.theme.FloatingBarFill
import cc.skysparkle.matewave.ui.theme.Lime
import cc.skysparkle.matewave.ui.theme.OnAccent
import cc.skysparkle.matewave.ui.theme.PanelBorder

enum class BottomTab { HOME, FRIENDS, SETTINGS, ACCOUNT }

/** Floating ledge; the open tab is a light block with its name, the others are plain icons. On a wide screen it stands on the left. */
@Composable
fun AppBottomBar(
    current: BottomTab,
    onHomeClick: () -> Unit,
    onFriendsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAccountClick: () -> Unit,

    accountAvatarBase64: String? = null
) {
    val tabs = listOf(
        Tab(stringResource(R.string.nav_home), BottomTab.HOME, onHomeClick) { AppIcon(R.drawable.ic_home, size = 24.dp, tint = it) },
        Tab(stringResource(R.string.nav_friends), BottomTab.FRIENDS, onFriendsClick) { AppIcon(R.drawable.ic_friends, size = 24.dp, tint = it) },
        Tab(stringResource(R.string.nav_settings), BottomTab.SETTINGS, onSettingsClick) { AppIcon(R.drawable.ic_settings, size = 24.dp, tint = it) },
        Tab(stringResource(R.string.account_title), BottomTab.ACCOUNT, onAccountClick) { tint ->
            val bitmap = rememberChatImage(accountAvatarBase64, AVATAR_MAX_DIMENSION_PX)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(28.dp).clip(CircleShape)
                )
            } else {
                AppIcon(R.drawable.ic_default_avatar, size = 24.dp, tint = tint)
            }
        }
    )
    val shape = RoundedCornerShape(16.dp)
    if (isWide()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
                .width(88.dp)
                .clip(shape)
                .background(FloatingBarFill)
                .border(1.dp, PanelBorder, shape)
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEach { RailItem(it, it.tab == current) }
        }
        return
    }
    // On a tablet the ledge stays within reach instead of spanning the screen
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentWidth()
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(shape)
            .background(FloatingBarFill)
            .border(1.dp, PanelBorder, shape)
            .padding(6.dp)
            .height(48.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { NavItem(it.label, it.tab == current, it.onClick, it.icon) }
    }
}

private class Tab(val label: String, val tab: BottomTab, val onClick: () -> Unit, val icon: @Composable (tint: Color) -> Unit)

/** A tab on the left edge: the icon with its name under it. */
@Composable
private fun RailItem(tab: Tab, active: Boolean) {
    val tint = if (active) OnAccent else ink.copy(alpha = 0.7f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) Lime else Color.Transparent)
            .semantics(mergeDescendants = true) {
                contentDescription = tab.label
                selected = active
            }
            .clickable(role = Role.Tab, onClick = tab.onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tab.icon(tint)
        Text(
            tab.label,
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics { }
        )
    }
}

/** Every screen has its own bar, so a tab never changes between active and inactive while shown. */
@Composable
private fun RowScope.NavItem(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    icon: @Composable (tint: Color) -> Unit
) {
    val fill by animateColorAsState(if (active) Lime else Lime.copy(alpha = 0f), label = "navFill")
    Row(
        modifier = Modifier
            .weight(if (active) 1.9f else 1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(11.dp))
            .background(fill)
            .semantics {
                contentDescription = label
                selected = active
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon(if (active) OnAccent else ink.copy(alpha = 0.62f))
        if (active) {
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                color = OnAccent,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics { }
            )
        }
    }
}
