package cc.skysparkle.matewave.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.RatePrompt
import cc.skysparkle.matewave.ui.theme.ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// Shows the rating question after a few seconds in the main menu, when RatePrompt allows it.
// Only the menu hosts it, so it never interrupts a game.
@Composable
fun RatePromptHost() {
    val context = LocalContext.current
    var show by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(RatePrompt.DELAY_MS)
        if (withContext(Dispatchers.IO) { RatePrompt.shouldAsk(context) }) show = true
    }
    if (!show) return
    AppDialog(
        onDismissRequest = {
            RatePrompt.later(context)
            show = false
        },
        title = stringResource(R.string.rate_title, stringResource(R.string.app_title)),
        actions = {
            DialogAction(
                stringResource(R.string.rate_never),
                onClick = {
                    RatePrompt.never(context)
                    show = false
                },
                color = ink.copy(alpha = 0.75f)
            )
            DialogAction(
                stringResource(R.string.rate_later),
                onClick = {
                    RatePrompt.later(context)
                    show = false
                },
                color = ink.copy(alpha = 0.75f)
            )
            DialogAction(
                stringResource(R.string.rate_now),
                onClick = {
                    RatePrompt.rate(context)
                    show = false
                }
            )
        }
    ) {
        DialogText(stringResource(R.string.rate_text))
    }
}
