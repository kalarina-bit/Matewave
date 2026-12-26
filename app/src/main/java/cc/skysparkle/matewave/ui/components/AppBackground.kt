package cc.skysparkle.matewave.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import cc.skysparkle.matewave.R
import cc.skysparkle.matewave.ui.theme.AppBackground
import cc.skysparkle.matewave.ui.theme.AppThemeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object BackgroundAssetCache {
    @Volatile private var bitmap: ImageBitmap? = null

    fun cached(): ImageBitmap? = bitmap

    fun load(context: Context): ImageBitmap? {
        bitmap?.let { return it }
        synchronized(this) {
            bitmap?.let { return it }
            val metrics = context.resources.displayMetrics
            val target = maxOf(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, R.drawable.bg_grain, bounds)

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > target * 2) sample *= 2

            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
            }
            val decoded = runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.bg_grain, options)
                    ?.asImageBitmap()
            }.getOrNull()
            bitmap = decoded
            return decoded
        }
    }
}

/** The other styles keep only the lines of the grain, so it never fights their colours. */
private val NeutralGrain = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** Smoked walnut: its grain runs down the screen in long waves, the Matewave signature. */
@Composable
fun AppBackdrop() {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf(BackgroundAssetCache.cached()) }

    LaunchedEffect(Unit) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) { BackgroundAssetCache.load(context) }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(AppBackground)) {
        bitmap?.let { image ->
            Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                colorFilter = if (AppThemeState.palette.wooden) null else NeutralGrain,
                alpha = if (AppThemeState.palette.wooden) 1f else 0.5f
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val shade = Brush.verticalGradient(
                        0.00f to AppBackground.copy(alpha = 0.12f),
                        0.45f to AppBackground.copy(alpha = 0.45f),
                        1.00f to AppBackground.copy(alpha = 0.78f)
                    )
                    onDrawBehind {
                        drawRect(shade)
                    }
                }
        )
    }
}
