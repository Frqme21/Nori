package frqme.isa.nori.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * The launcher's one glass surface: backdrop blur from Haze, a translucent
 * depth tint at [opacity], a wallpaper-accent hairline border and a short
 * top-edge sheen. Sheets, popups and pills all wear the same skin so glass
 * never turns into an opaque dark box.
 *
 * Without a [hazeState] (no wallpaper to sample) the tint falls back to nearly
 * solid so text stays legible.
 */
@Composable
fun NoriGlassCard(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    opacity: Float = 0.42f,
    tint: Color = Color(0xFF0B0F18),
    blurRadius: Dp = 20.dp,
    accent: Color = Color.White,
    borderWidth: Dp = 0.75.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    // Chrome-like sheen: fades out well before the middle of the surface.
    val sheenHeight = with(LocalDensity.current) { 64.dp.toPx() }
    Box(
        modifier
            .clip(shape)
            .then(
                if (hazeState != null) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = Color.Transparent,
                            tint = HazeTint(tint.copy(alpha = opacity)),
                            blurRadius = blurRadius,
                            noiseFactor = 0f,
                        ),
                    )
                } else {
                    Modifier.background(tint.copy(alpha = 0.94f))
                },
            )
            .border(
                BorderStroke(
                    borderWidth,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            accent.copy(alpha = 0.32f),
                            Color.White.copy(alpha = 0.05f),
                        ),
                    ),
                ),
                shape,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        if (opacity > 0.01f) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.White.copy(alpha = 0.12f),
                                0.55f to Color.White.copy(alpha = 0.02f),
                                1f to Color.Transparent,
                            ),
                            startY = 0f,
                            endY = sheenHeight,
                        ),
                    ),
            )
        }
        content()
    }
}
