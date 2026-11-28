package frqme.isa.nori.belt

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import frqme.isa.nori.settings.WallpaperSwitcherStyle
import frqme.isa.nori.wallpaper.PaletteExtractor
import frqme.isa.nori.wallpaper.WallpaperPreview
import frqme.isa.nori.wallpaper.WallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Shared spring for every non-Belt selector, matching the Belt's snap feel. */
private fun switcherSpring() = spring<Float>(
    stiffness = Spring.StiffnessMediumLow,
    dampingRatio = 0.86f,
)

@Composable
private fun rememberSwitcherOffset(
    activeIndex: Int,
    spacingPx: Float,
): Animatable<Float, AnimationVector1D> {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(activeIndex, spacingPx) {
        offset.animateTo(-activeIndex * spacingPx, switcherSpring())
    }
    return offset
}

/**
 * Tap/drag surface shared by the three alternate layouts. Taps resolve to the
 * measured center of the nearest card instead of the finger point, so the iris
 * always opens from the item itself.
 */
@Composable
private fun Modifier.switcherInput(
    offset: Animatable<Float, AnimationVector1D>,
    spacingPx: Float,
    lastIndex: Int,
    centerFor: (Int) -> Offset,
    onActiveIndexChange: (Int) -> Unit,
    onSelect: (Int, Offset) -> Unit,
): Modifier {
    if (lastIndex < 0) return this
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val activeState = rememberUpdatedState(onActiveIndexChange)
    val selectState = rememberUpdatedState(onSelect)
    val centerState = rememberUpdatedState(centerFor)

    fun snappedIndex(dy: Float): Int =
        (-dy / spacingPx).roundToInt().coerceIn(0, lastIndex)

    return this
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { position ->
                    val centers = (0..lastIndex).map { centerState.value(it) }
                    val index = centers.indices.minByOrNull {
                        (centers[it] - position).getDistanceSquared()
                    } ?: 0
                    selectState.value(index, centers[index])
                },
            )
        }
        .pointerInput(Unit) {
            detectVerticalDragGestures(
                onVerticalDrag = { change, deltaY ->
                    change.consume()
                    val next = (offset.value + deltaY).coerceIn(
                        -lastIndex * spacingPx,
                        0f,
                    )
                    scope.launch { offset.snapTo(next) }
                    activeState.value(snappedIndex(next))
                },
                onDragEnd = {
                    val target = snappedIndex(offset.value)
                    activeState.value(target)
                    view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
                    scope.launch { offset.animateTo(-target * spacingPx, switcherSpring()) }
                },
                onDragCancel = {
                    activeState.value(snappedIndex(offset.value))
                },
            )
        }
}

/** Preview card used by all three alternate layouts. */
@Composable
private fun SwitcherCard(
    preset: WallpaperPreset,
    isCentered: Boolean,
    accent: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette by produceState(initialValue = emptyList<Int>(), key1 = context, key2 = preset) {
        value = withContext(Dispatchers.Default) {
            PaletteExtractor.forPreset(context, preset)
        }
    }
    val borderAccent = palette.firstOrNull()?.let { Color(it) } ?: accent

    Box(
        modifier
            .clip(shape)
            .then(
                Modifier.border(
                    width = if (isCentered) 1.75.dp else 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (isCentered) 0.82f else 0.32f),
                            borderAccent.copy(alpha = if (isCentered) 0.95f else 0.42f),
                        ),
                    ),
                    shape = shape,
                ),
            ),
    ) {
        WallpaperPreview(
            source = preset.source,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = if (isCentered) 0.03f else 0.16f)),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 12.dp),
        ) {
            Text(
                text = preset.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Medium,
            )
            Spacer(Modifier.height(6.dp))
            Row {
                palette.take(4).forEach { argb ->
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(0.75.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    )
                    Spacer(Modifier.width(4.dp))
                }
            }
        }
    }
}

/** Pointy-top regular hexagon: height = 2s, width = sqrt(3)s. */
private fun hexagonShape(): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w / 2f, 0f)
    lineTo(w, h * 0.25f)
    lineTo(w, h * 0.75f)
    lineTo(w / 2f, h)
    lineTo(0f, h * 0.75f)
    lineTo(0f, h * 0.25f)
    close()
}

/**
 * Vertical honeycomb S-curve: cards enter bottom-right, pass through the
 * focal center with a small scale boost, and leave top-left in a stagger.
 */
@Composable
fun HexSCurveSwitcher(
    presets: List<WallpaperPreset>,
    activeIndex: Int,
    accent: Color,
    onActiveIndexChange: (Int) -> Unit,
    onSelect: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val spacing = with(density) { 148.dp.toPx() }
    val cardWidth = 168.dp
    val cardHeight = 194.dp
    val cardWidthPx = with(density) { cardWidth.toPx() }
    val cardHeightPx = with(density) { cardHeight.toPx() }
    val curveAmplitude = with(density) { 96.dp.toPx() }
    val stagger = with(density) { 14.dp.toPx() }
    val offset = rememberSwitcherOffset(activeIndex, spacing)
    val centers = remember { mutableStateMapOf<Int, Offset>() }
    val hex = remember { hexagonShape() }
    val lastIndex = (presets.size - 1).coerceAtLeast(0)

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val centerX = with(density) { maxWidth.toPx() } / 2f
        val centerY = with(density) { maxHeight.toPx() } / 2f

        fun curveCenter(index: Int): Offset {
            val relative = (index * spacing + offset.value) / spacing
            val bend = sin(relative.toDouble() * PI / 3.0).toFloat().coerceIn(-1f, 1f)
            val offsetX = if (index % 2 == 0) -stagger else stagger
            return Offset(
                x = centerX + bend * curveAmplitude + offsetX,
                y = centerY + relative * spacing,
            )
        }

        fun centerFor(index: Int): Offset = centers[index] ?: curveCenter(index)

        presets.forEachIndexed { index, preset ->
            val relative = (index * spacing + offset.value) / spacing
            val center = curveCenter(index)
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (center.x - cardWidthPx / 2f).roundToInt(),
                            (center.y - cardHeightPx / 2f).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        val distance = abs(relative).coerceAtMost(4f)
                        val focus = (1f - distance).coerceAtLeast(0f)
                        val scale = (0.56f + 0.52f * focus).coerceIn(0.52f, 1.08f)
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - distance * 0.34f).coerceIn(0f, 1f)
                        rotationZ = -relative * 7f
                        cameraDistance = 12f * density.density
                    }
                    .zIndex(if (index == activeIndex) 2f else 1f)
                    .onGloballyPositioned { coordinates ->
                        centers[index] = coordinates.positionInRoot() + Offset(
                            coordinates.size.width / 2f,
                            coordinates.size.height / 2f,
                        )
                    }
                    .width(cardWidth)
                    .height(cardHeight),
            ) {
                SwitcherCard(
                    preset = preset,
                    isCentered = index == activeIndex,
                    accent = accent,
                    shape = hex,
                )
            }
        }

        Box(
            Modifier.fillMaxSize().switcherInput(
                offset = offset,
                spacingPx = spacing,
                lastIndex = lastIndex,
                centerFor = { index -> centerFor(index) },
                onActiveIndexChange = onActiveIndexChange,
                onSelect = onSelect,
            ),
        )
    }
}

/**
 * Semicircular arc anchored to the active belt side. The middle of the arc
 * bulges toward the screen center, keeping every card within thumb reach.
 */
@Composable
fun OrbitArcSwitcher(
    presets: List<WallpaperPreset>,
    activeIndex: Int,
    accent: Color,
    onActiveIndexChange: (Int) -> Unit,
    onSelect: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier,
    side: () -> Float = { TiltDirection.RIGHT.cardSide },
) {
    val density = LocalDensity.current
    val spacing = with(density) { 128.dp.toPx() }
    val cardWidth = 240.dp
    val cardHeight = 132.dp
    val cardWidthPx = with(density) { cardWidth.toPx() }
    val edge = with(density) { 24.dp.toPx() }
    val offset = rememberSwitcherOffset(activeIndex, spacing)
    val centers = remember { mutableStateMapOf<Int, Offset>() }
    val lastIndex = (presets.size - 1).coerceAtLeast(0)

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val centerY = with(density) { maxHeight.toPx() } / 2f

        fun arcCenter(index: Int): Offset {
            val relative = (index * spacing + offset.value) / spacing
            val theta = (relative.toDouble() * 0.42 * PI).coerceIn(-PI / 2, PI / 2)
            val beltSide = side().coerceIn(-1f, 1f)
            val edgeCenter = if (beltSide >= 0f) {
                widthPx - edge - cardWidthPx / 2f
            } else {
                edge + cardWidthPx / 2f
            }
            val bulge = (widthPx * 0.30f).coerceAtMost(cardWidthPx * 1.35f)
            return Offset(
                x = edgeCenter - beltSide * bulge * (1f - cos(theta).toFloat()),
                y = centerY + sin(theta).toFloat() * with(density) { maxHeight.toPx() } * 0.34f,
            )
        }

        fun centerFor(index: Int): Offset = centers[index] ?: arcCenter(index)

        presets.forEachIndexed { index, preset ->
            val relative = (index * spacing + offset.value) / spacing
            val center = arcCenter(index)
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (center.x - cardWidthPx / 2f).roundToInt(),
                            (center.y - cardHeight.toPx() / 2f).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        val distance = abs(relative).coerceAtMost(4f)
                        val scale = (1f - distance * 0.09f).coerceIn(0.62f, 1f)
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - distance * 0.3f).coerceIn(0f, 1f)
                        rotationZ = side() * relative * 8f
                        rotationY = -side() * 10f
                        cameraDistance = 14f * density.density
                    }
                    .zIndex(if (index == activeIndex) 2f else 1f)
                    .onGloballyPositioned { coordinates ->
                        centers[index] = coordinates.positionInRoot() + Offset(
                            coordinates.size.width / 2f,
                            coordinates.size.height / 2f,
                        )
                    }
                    .width(cardWidth)
                    .height(cardHeight),
            ) {
                SwitcherCard(
                    preset = preset,
                    isCentered = index == activeIndex,
                    accent = accent,
                    shape = RoundedCornerShape(24.dp),
                )
            }
        }

        Box(
            Modifier.fillMaxSize().switcherInput(
                offset = offset,
                spacingPx = spacing,
                lastIndex = lastIndex,
                centerFor = { index -> centerFor(index) },
                onActiveIndexChange = onActiveIndexChange,
                onSelect = onSelect,
            ),
        )
    }
}

/** Vertical 3D coverflow: neighbors overlap and tilt while the middle pops. */
@Composable
fun DepthDeckSwitcher(
    presets: List<WallpaperPreset>,
    activeIndex: Int,
    accent: Color,
    onActiveIndexChange: (Int) -> Unit,
    onSelect: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val spacing = with(density) { 92.dp.toPx() }
    val cardWidth = 260.dp
    val cardHeight = 136.dp
    val cardWidthPx = with(density) { cardWidth.toPx() }
    val cardHeightPx = with(density) { cardHeight.toPx() }
    val offset = rememberSwitcherOffset(activeIndex, spacing)
    val centers = remember { mutableStateMapOf<Int, Offset>() }
    val lastIndex = (presets.size - 1).coerceAtLeast(0)

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val centerX = with(density) { maxWidth.toPx() } / 2f
        val centerY = with(density) { maxHeight.toPx() } / 2f

        fun deckCenter(index: Int): Offset = Offset(
            x = centerX,
            y = centerY + index * spacing + offset.value,
        )

        fun centerFor(index: Int): Offset = centers[index] ?: deckCenter(index)

        presets.forEachIndexed { index, preset ->
            val relative = (index * spacing + offset.value) / spacing
            val center = deckCenter(index)
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (center.x - cardWidthPx / 2f).roundToInt(),
                            (center.y - cardHeightPx / 2f).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        val distance = abs(relative).coerceAtMost(4f)
                        val focus = (1f - distance.coerceAtMost(1f)).coerceAtLeast(0f)
                        val scale = 0.8f + 0.36f * focus * focus
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - distance * 0.24f).coerceIn(0f, 1f)
                        rotationX = (-relative * 18f).coerceIn(-36f, 36f)
                        cameraDistance = 10f * density.density
                    }
                    .zIndex(if (index == activeIndex) 3f else 1f / (distanceForZ(relative) + 1f))
                    .onGloballyPositioned { coordinates ->
                        centers[index] = coordinates.positionInRoot() + Offset(
                            coordinates.size.width / 2f,
                            coordinates.size.height / 2f,
                        )
                    }
                    .width(cardWidth)
                    .height(cardHeight),
            ) {
                SwitcherCard(
                    preset = preset,
                    isCentered = index == activeIndex,
                    accent = accent,
                    shape = RoundedCornerShape(22.dp),
                )
            }
        }

        Box(
            Modifier.fillMaxSize().switcherInput(
                offset = offset,
                spacingPx = spacing,
                lastIndex = lastIndex,
                centerFor = { index -> centerFor(index) },
                onActiveIndexChange = onActiveIndexChange,
                onSelect = onSelect,
            ),
        )
    }
}

private fun distanceForZ(relative: Float): Float = abs(relative).coerceAtMost(4f)

/** Quick layout switcher shown over any of the four wallpaper selectors. */
@Composable
fun SwitcherStylePill(
    style: WallpaperSwitcherStyle,
    accent: Color,
    onSelect: (WallpaperSwitcherStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF0B101B).copy(alpha = 0.62f))
            .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50)),
    ) {
        Row(
            Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
        ) {
            WallpaperSwitcherStyle.entries.forEach { option ->
                val active = option == style
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) accent.copy(alpha = 0.94f)
                            else Color.White.copy(alpha = 0.08f),
                        )
                        .clickable(onClick = { onSelect(option) })
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option.shortLabel,
                        color = if (active) Color(0xFF0F172A) else Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}
