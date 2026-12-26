package cc.skysparkle.matewave.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import cc.skysparkle.matewave.R
import androidx.compose.ui.unit.sp

// The interface colours follow the selected style (see AppPalette); reading them in
// composition subscribes the screen, so a new style recolours everything at once.

/** Accent: highlights, selected states and progress. */
val ChessGreen: Color get() = AppThemeState.palette.accent

/** The one colour for the main action on a screen. */
val Lime: Color get() = AppThemeState.palette.action

/** Text and icons on top of [ChessGreen] or [Lime]. */
val OnAccent: Color get() = AppThemeState.palette.onAccent

val AppBackground: Color get() = AppThemeState.palette.background
val Surface1: Color get() = AppThemeState.palette.surface1
val Surface2: Color get() = AppThemeState.palette.surface2

val HighlightMove = Color(0x8C2F7D4F)
val HighlightCheck = Color(0x99D8391F)
val HighlightLastMove = Color(0x73A9BC3C)
val HighlightHint = Color(0x99FFC107)

/** Display face for headings: a serif with chiselled strokes, like letters cut into wood. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun carved(weight: FontWeight) = Font(
    R.font.piazzolla, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val DisplayFont = FontFamily(carved(FontWeight.SemiBold), carved(FontWeight.Bold), carved(FontWeight.ExtraBold))

/** Text face for everything else. Characters it lacks (CJK, symbols) fall back to the system font. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun plain(weight: FontWeight) = Font(
    R.font.commissioner, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val TextFont = FontFamily(plain(FontWeight.Normal), plain(FontWeight.Medium), plain(FontWeight.SemiBold), plain(FontWeight.Bold))

private val base = Typography()

private fun TextStyle.display(weight: FontWeight) =
    copy(fontFamily = DisplayFont, fontWeight = weight, letterSpacing = 0.sp)

private fun TextStyle.text(weight: FontWeight) = copy(fontFamily = TextFont, fontWeight = weight)

private val AppTypography = Typography(
    displayLarge = base.displayLarge.display(FontWeight.Bold),
    displayMedium = base.displayMedium.display(FontWeight.Bold),
    displaySmall = base.displaySmall.display(FontWeight.Bold),
    headlineLarge = base.headlineLarge.display(FontWeight.Bold),
    headlineMedium = base.headlineMedium.display(FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontSize = 25.sp, lineHeight = 30.sp).display(FontWeight.SemiBold),
    titleLarge = base.titleLarge.text(FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontSize = 17.sp, letterSpacing = 0.sp).text(FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontSize = 15.sp, letterSpacing = 0.sp).text(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(letterSpacing = 0.sp).text(FontWeight.Medium),
    bodyMedium = base.bodyMedium.copy(fontSize = 15.sp, letterSpacing = 0.sp).text(FontWeight.Medium),
    bodySmall = base.bodySmall.copy(fontSize = 13.sp, letterSpacing = 0.sp).text(FontWeight.Medium),
    labelLarge = base.labelLarge.copy(fontSize = 15.sp, letterSpacing = 0.sp).text(FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontSize = 13.sp, letterSpacing = 0.sp).text(FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(fontSize = 12.sp, letterSpacing = 0.sp).text(FontWeight.SemiBold)
)

/** Large hero heading on the home screen. */
val HeroTextStyle = TextStyle(
    fontFamily = DisplayFont,
    fontSize = 52.sp,
    lineHeight = 54.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.3).sp
)

/** The app has a single dark theme; system bars are set up in MainActivity. */
@Composable
fun MatewaveTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = ChessGreen,
        onPrimary = OnAccent,
        secondary = Lime,
        onSecondary = OnAccent,
        background = AppBackground,
        surface = Surface1,
        surfaceVariant = Surface2
    )
    MaterialTheme(colorScheme = scheme, typography = AppTypography) {
        // Text and icons without their own colour are light, so nothing turns black on the dark background
        CompositionLocalProvider(LocalContentColor provides ink, content = content)
    }
}

@Composable
fun whiteOutlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = ink,
    unfocusedTextColor = ink,
    focusedBorderColor = ChessGreen,
    unfocusedBorderColor = ink.copy(alpha = 0.2f),
    focusedLabelColor = ChessGreen,
    unfocusedLabelColor = ink.copy(alpha = 0.6f),
    cursorColor = ChessGreen
)
