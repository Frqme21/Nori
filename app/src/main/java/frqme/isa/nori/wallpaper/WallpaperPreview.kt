package frqme.isa.nori.wallpaper

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource

/**
 * Lightweight preview used on belt cards. Deliberately avoids spinning up an
 * ExoPlayer instance for each video card — video presets fall back to a
 * gradient swatch until a cheaper thumbnail pipeline is added.
 */
@Composable
fun WallpaperPreview(
    source: WallpaperSource,
    modifier: Modifier = Modifier,
) {
    when (source) {
        is WallpaperSource.Resource -> Image(
            painter = painterResource(source.resId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )

        is WallpaperSource.ImageUri -> {
            val context = LocalContext.current
            val bitmap = remember(source.uri, context) {
                runCatching {
                    val stream = if (source.uri.scheme == "file") {
                        source.uri.path?.let { java.io.FileInputStream(it) }
                    } else {
                        context.contentResolver.openInputStream(source.uri)
                    }
                    stream?.use { input -> BitmapFactory.decodeStream(input) }
                }.getOrNull()?.asImageBitmap()
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = modifier,
                )
            } else {
                Fallback(modifier)
            }
        }

        is WallpaperSource.Solid -> Box(modifier.background(Color(source.argb)))

        is WallpaperSource.Gradient -> Box(
            modifier.background(Brush.linearGradient(source.argbColors.map { Color(it) })),
        )

        is WallpaperSource.VideoUri -> Fallback(modifier)
    }
}

@Composable
private fun Fallback(modifier: Modifier) {
    Box(
        modifier.background(
            Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF334155))),
        ),
    )
}
