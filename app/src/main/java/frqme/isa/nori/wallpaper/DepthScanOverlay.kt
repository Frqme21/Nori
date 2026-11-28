package frqme.isa.nori.wallpaper

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * The cinematic scan reticle. While the model is starting it sweeps the whole
 * wallpaper; once a subject is found it tightens into a glowing outline around
 * that part of the image.
 */
@Composable
fun DepthScanOverlay(
    sourceUri: Uri?,
    bounds: DepthBounds?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val imageSize = remember(sourceUri) { sourceUri?.let(::readImageSize) }
    val transition = rememberInfiniteTransition(label = "depth-scan")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "depth-sweep",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(820),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "depth-pulse",
    )

    Canvas(modifier.fillMaxSize()) {
        val strokePx = with(density) { 2.dp.toPx() }
        val radius = CornerRadius(with(density) { 26.dp.toPx() })
        val target = subjectRect(
            bounds = bounds,
            imageSize = imageSize,
            canvasWidth = size.width,
            canvasHeight = size.height,
        )

        // Wide soft strokes under a crisp one read as a glow without a blur
        // pass, so the scan stays cheap at full-screen size.
        val grow = (pulse - 1f) * with(density) { 10.dp.toPx() }
        drawRoundRect(
            color = accent.copy(alpha = 0.10f),
            topLeft = Offset(target.left - grow, target.top - grow),
            size = androidx.compose.ui.geometry.Size(
                target.width + grow * 2f,
                target.height + grow * 2f,
            ),
            cornerRadius = radius,
            style = Stroke(width = with(density) { 18.dp.toPx() }),
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.38f),
            topLeft = Offset(target.left - grow / 2f, target.top - grow / 2f),
            size = androidx.compose.ui.geometry.Size(
                target.width + grow,
                target.height + grow,
            ),
            cornerRadius = radius,
            style = Stroke(width = with(density) { 8.dp.toPx() }),
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.92f),
            topLeft = Offset(target.left, target.top),
            size = target.size,
            cornerRadius = radius,
            style = Stroke(width = strokePx),
        )

        val y = target.top + sweep * target.height
        drawLine(
            color = accent.copy(alpha = 0.52f),
            start = Offset(target.left, y),
            end = Offset(target.right, y),
            strokeWidth = strokePx,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = with(density) { 4.dp.toPx() },
            center = Offset(target.left + sweep * target.width, y),
        )
    }
}

private fun subjectRect(
    bounds: DepthBounds?,
    imageSize: Pair<Int, Int>?,
    canvasWidth: Float,
    canvasHeight: Float,
): Rect {
    val left: Float
    val top: Float
    val right: Float
    val bottom: Float
    if (bounds != null && imageSize != null) {
        val (imageWidth, imageHeight) = imageSize
        val scale = max(canvasWidth / imageWidth, canvasHeight / imageHeight)
        val drawnWidth = imageWidth * scale
        val drawnHeight = imageHeight * scale
        val offsetX = (canvasWidth - drawnWidth) / 2f
        val offsetY = (canvasHeight - drawnHeight) / 2f
        left = offsetX + bounds.left * drawnWidth
        top = offsetY + bounds.top * drawnHeight
        right = offsetX + bounds.right * drawnWidth
        bottom = offsetY + bounds.bottom * drawnHeight
    } else if (bounds != null) {
        left = bounds.left * canvasWidth
        top = bounds.top * canvasHeight
        right = bounds.right * canvasWidth
        bottom = bounds.bottom * canvasHeight
    } else {
        left = canvasWidth * 0.2f
        top = canvasHeight * 0.24f
        right = canvasWidth * 0.8f
        bottom = canvasHeight * 0.72f
    }

    val padding = min(canvasWidth, canvasHeight) * 0.02f
    return Rect(
        left = max(0f, left - padding),
        top = max(0f, top - padding),
        right = min(canvasWidth, right + padding),
        bottom = min(canvasHeight, bottom + padding),
    )
}

private fun readImageSize(uri: Uri): Pair<Int, Int>? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        if (uri.scheme == "file") {
            uri.path?.let { BitmapFactory.decodeFile(it, options) }
        } else {
            null
        }
    }
    return if (options.outWidth > 0 && options.outHeight > 0) {
        options.outWidth to options.outHeight
    } else {
        null
    }
}
