package frqme.isa.nori.wallpaper

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun IrisWallpaperLayer(
    current: WallpaperPreset,
    previous: WallpaperPreset?,
    tapCenter: Offset?,
    isAnimating: Boolean,
    blurRadius: () -> Float,
    grainIntensity: Float,
    onAnimationEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(isAnimating, previous, tapCenter) {
        if (isAnimating && previous != null && tapCenter != null) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
            )
            onAnimationEnd()
        } else {
            progress.snapTo(1f)
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val cx = tapCenter?.x ?: (w / 2f)
        val cy = tapCenter?.y ?: (h / 2f)
        val maxDist = if (w > 0f && h > 0f) {
            hypot(max(cx, w - cx), max(cy, h - cy))
        } else 0f
        val radius = if (isAnimating && previous != null && tapCenter != null) {
            progress.value * maxDist
        } else {
            maxDist
        }

        if (isAnimating && previous != null && tapCenter != null) {
            // Draw previous as base
            WallpaperCanvas(
                preset = previous,
                blurRadius = blurRadius,
                grainIntensity = grainIntensity,
            )
            // Draw current clipped
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (radius > 0f) {
                            val path = Path().apply {
                                addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                            }
                            clipPath(path) { this@drawWithContent.drawContent() }
                        } else {
                            // draw nothing
                        }
                    }
            ) {
                WallpaperCanvas(
                    preset = current,
                    blurRadius = blurRadius,
                    grainIntensity = grainIntensity,
                )
            }

        } else {
            WallpaperCanvas(
                preset = current,
                blurRadius = blurRadius,
                grainIntensity = grainIntensity,
            )
        }
    }
}
