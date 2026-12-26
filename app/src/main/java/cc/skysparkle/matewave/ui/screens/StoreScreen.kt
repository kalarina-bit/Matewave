package cc.skysparkle.matewave.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cc.skysparkle.alata.sdk.AlataLicense.Result
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.Store
import cc.skysparkle.matewave.data.Backup
import cc.skysparkle.matewave.ui.components.GlassButton
import cc.skysparkle.matewave.ui.components.GlassOutlinedButton
import cc.skysparkle.matewave.ui.theme.Lime
import cc.skysparkle.matewave.ui.theme.ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shows [content] to a copy that Alata has installed, otherwise explains where to get one. */
@Composable
fun StoreGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val result by Store.result.collectAsState()
    // Checked again on every return to the app: the player may just have installed Alata
    LifecycleResumeEffect(Unit) {
        Store.check(context)
        onPauseOrDispose { }
    }
    // A confirmed copy opens at once and is checked meanwhile
    val confirmed = remember { Store.allows(context) }
    when (val current = result) {
        null -> if (confirmed) content() else StoreChecking()
        Result.LICENSED -> content()
        else -> StoreScreen(current)
    }
}

@Composable
private fun StoreChecking() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(32.dp), color = Lime, strokeWidth = 3.dp)
    }
}

@StringRes
private fun reasonText(result: Result): Int = when (result) {
    Result.STORE_MISSING -> R.string.store_missing
    Result.STORE_NOT_GENUINE -> R.string.store_not_genuine
    Result.NOT_FROM_STORE -> R.string.store_not_from
    Result.NOT_IN_STORE -> R.string.store_not_listed
    Result.OFFLINE, Result.LICENSED -> R.string.store_offline
}

@Composable
internal fun StoreScreen(result: Result) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val played = remember { !Onboarding.needed(context) }
    val backupSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")?.use { Backup.write(context, it) } != null }
                    .getOrDefault(false)
            }
            Toast.makeText(context, if (saved) R.string.backup_saved else R.string.backup_failed, Toast.LENGTH_SHORT).show()
        }
    }
    Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(painterResource(R.drawable.piece_wood_white_knight), contentDescription = null, modifier = Modifier.size(176.dp))
            Text(
                stringResource(R.string.store_title),
                color = ink,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(reasonText(result)),
                color = ink.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            val wide = Modifier.fillMaxWidth()
            when (result) {
                Result.STORE_MISSING, Result.STORE_NOT_GENUINE -> {
                    GlassButton({ Store.openSite(context) }, wide) { StoreLabel(R.string.store_get) }
                    GlassOutlinedButton({ Store.openPageOnSite(context) }, wide) { StoreLabel(R.string.store_page) }
                }
                Result.NOT_FROM_STORE -> GlassButton({ Store.openPage(context) }, wide) { StoreLabel(R.string.store_open_page) }
                Result.NOT_IN_STORE -> GlassButton({ Store.open(context) }, wide) { StoreLabel(R.string.store_open) }
                Result.OFFLINE, Result.LICENSED -> Unit
            }
            GlassOutlinedButton({ Store.check(context) }, wide) { StoreLabel(R.string.store_retry) }
            // Replacing this copy starts with an empty app: the games and the progress go into a file first
            if (played && result != Result.OFFLINE) {
                Text(
                    stringResource(R.string.store_backup_hint),
                    color = ink.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                )
                GlassOutlinedButton({ backupSaver.launch(Backup.fileName()) }, wide) { StoreLabel(R.string.backup_create) }
            }
        }
    }
}

@Composable
private fun StoreLabel(@StringRes text: Int) {
    Text(stringResource(text), maxLines = 1, overflow = TextOverflow.Ellipsis)
}
