package frqme.isa.nori.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import frqme.isa.nori.wallpaper.NoiseGrainOverlay

/**
 * Adaptive glass frame: a soft blurred wash and optional AGSL grain, with no
 * wallpaper thumbnail or border of its own. Wallpaper previews with borders
 * belong to belt cards only.
 */
@Composable
fun GlassContainer(
    style: GlassStyle,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val blurPx = with(density) { style.blurRadiusDp.dp.toPx() }
    val shape = RoundedCornerShape(style.cornerRadiusDp.dp)

    Box(modifier.clip(shape)) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    renderEffect = if (blurPx >= 1f) {
                        BlurEffect(blurPx, blurPx, TileMode.Clamp)
                    } else {
                        null
                    }
                }
                .background(
                    Brush.linearGradient(
                        listOf(
                            style.tint.copy(alpha = style.tintAlpha * 1.4f),
                            style.tint.copy(alpha = style.tintAlpha * 0.35f),
                        ),
                    ),
                ),
        )

        if (style.grainIntensity > 0f) {
            NoiseGrainOverlay(
                intensity = style.grainIntensity,
                modifier = Modifier.fillMaxSize(),
            )
        }

        content()
    }
}
