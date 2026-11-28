package frqme.isa.nori.belt

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import frqme.isa.nori.wallpaper.WallpaperPreset
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The physics-driven vertical belt. Cards are laid out by a single scroll
 * offset so scaling, skew, alpha and haptic snaps all derive from one source
 * of truth. A transparent input layer on top handles taps and drags anywhere
 * on the belt, not just on a card.
 */
@Composable
fun TiltedBelt(
    presets: List<WallpaperPreset>,
    activeIndex: Int,
    accent: Color,
    onActiveIndexChange: (Int) -> Unit,
    onSelect: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier,
    /** Animated side value: +1 belt right, -1 belt left. */
    side: () -> Float = { TiltDirection.RIGHT.cardSide },
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val cardSpacing = with(density) { 172.dp.toPx() }
    val cardHeight = with(density) { 132.dp.toPx() }
    val cardWidth = with(density) { 244.dp.toPx() }
    val edgeMargin = with(density) { 20.dp.toPx() }
    val offset = remember { Animatable(0f) }
    // A fresh install can have no user-added wallpapers yet. Keep the input
    // range valid even then; the parent ignores index 0 when the list is empty.
    val maxIndex = presets.lastIndex.coerceAtLeast(0)

    LaunchedEffect(activeIndex, cardSpacing) {
        offset.animateTo(
            targetValue = -activeIndex * cardSpacing,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.86f),
        )
    }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val centerY = with(density) { maxHeight.toPx() } / 2f
        val widthPx = with(density) { maxWidth.toPx() }
        val base = TiltDirection.RIGHT

        presets.forEachIndexed { index, preset ->
            BeltCard(
                preset = preset,
                isCentered = index == activeIndex,
                accent = accent,
                modifier = Modifier
                    .offset {
                        val dy = index * cardSpacing + offset.value
                        val rightBelt = (side().coerceIn(-1f, 1f) + 1f) / 2f
                        val cardX = edgeMargin + rightBelt * (widthPx - cardWidth - edgeMargin * 2f)
                        IntOffset(
                            x = cardX.roundToInt(),
                            y = (centerY + dy - cardHeight / 2f).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        val dy = index * cardSpacing + offset.value
                        val distance = abs(dy / cardSpacing).coerceAtMost(3f)
                        val scale = (1f - distance * 0.16f).coerceIn(0.52f, 1f)
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - distance * 0.48f).coerceIn(0f, 1f)
                        rotationZ = base.cardRotationZ * side()
                        rotationY = base.cardRotationY * side()
                        cameraDistance = 14f * density.density
                    }
                    .width(244.dp)
                    .height(132.dp),
            )
        }

        // Transparent top layer: drag and tap work from anywhere on screen.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { position ->
                            val index = ((position.y - centerY - offset.value) / cardSpacing)
                                .roundToInt()
                                .coerceIn(0, maxIndex)
                            onSelect(index, position)
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, deltaY ->
                            change.consume()
                            val next = (offset.value + deltaY).coerceIn(
                                -(maxIndex * cardSpacing),
                                0f,
                            )
                            scope.launch { offset.snapTo(next) }

                            val snapped = (-next / cardSpacing)
                                .roundToInt()
                                .coerceIn(0, maxIndex)
                            // Accent follows the live scroll, but the tick is
                            // reserved for the final snap to avoid buzzing.
                            if (snapped != activeIndex) {
                                onActiveIndexChange(snapped)
                            }
                        },
                        onDragEnd = {
                            val target = (-offset.value / cardSpacing)
                                .roundToInt()
                                .coerceIn(0, maxIndex)
                            onActiveIndexChange(target)
                            view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
                            scope.launch {
                                offset.animateTo(
                                    targetValue = -target * cardSpacing,
                                    animationSpec = spring(
                                        stiffness = Spring.StiffnessMediumLow,
                                        dampingRatio = 0.86f,
                                    ),
                                )
                            }
                        },
                        onDragCancel = {
                            val target = (-offset.value / cardSpacing)
                                .roundToInt()
                                .coerceIn(0, maxIndex)
                            onActiveIndexChange(target)
                        },
                    )
                },
        )
    }
}
