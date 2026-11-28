package frqme.isa.nori.wallpaper

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import java.io.FileInputStream

/**
 * Draws a transparent subject cutout over the full wallpaper. Both the base
 * image and this PNG are cropped identically, so the subject lands exactly
 * where ML Kit found it.
 */
@Composable
fun DepthSubjectImage(
    uri: Uri,
    modifier: Modifier = Modifier,
    alpha: () -> Float = { 1f },
) {
    val context = LocalContext.current
    val bitmap = remember(uri, context) {
        runCatching {
            val stream = if (uri.scheme == "file") {
                uri.path?.let(::FileInputStream)
            } else {
                context.contentResolver.openInputStream(uri)
            }
            stream?.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()?.asImageBitmap()
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.graphicsLayer { this.alpha = alpha().coerceIn(0f, 1f) },
        )
    }
}
