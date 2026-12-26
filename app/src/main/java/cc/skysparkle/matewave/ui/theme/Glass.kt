package cc.skysparkle.matewave.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val PanelFill: Color get() = Surface1
val PanelBorder: Color get() = ink.copy(alpha = 0.08f)

/** Corners as on a planed block of wood: eased, not round. */
val UiCornerRadius = 14.dp
val GlassShape: Shape = RoundedCornerShape(UiCornerRadius)
val BlockShape = RoundedCornerShape(12.dp)

val TabletMaxContentWidth = 600.dp
/** Landscape board screens: board and side panel together. */
val LandscapeMaxContentWidth = 1200.dp

fun Modifier.glass(): Modifier = this
    .clip(GlassShape)
    .background(PanelFill)

val DialogScrimColor = Color.Black.copy(alpha = 0.70f)

val FloatingBarFill: Color get() = Surface2
