package frqme.isa.nori.belt

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import frqme.isa.nori.R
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

/** Card body shared by the incoming and outgoing center previews. */
@Composable
private fun TickerCard(
    preset: WallpaperPreset,
    accent: Color,
    modifier: Modifier = Modifier,
    showApplyHint: Boolean = false,
) {
    Box(modifier) {
        SwitcherCard(
            preset = preset,
            isCentered = true,
            accent = accent,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxSize(),
        )
        if (showApplyHint) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF0B101B).copy(alpha = 0.62f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(R.string.wallpaper_tap_to_apply),
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * A wallpaper ticker: small previews run off both screen edges along the
 * bottom. The selected tick leaves the line and arcs up to a large preview in
 * the middle. Tapping that preview puffs it up, drops it, then hands off to the
 * shared iris reveal over the old wallpaper.
 */
@Composable
fun ArcTickerSwitcher(
    presets: List<WallpaperPreset>,
    activeIndex: Int,
    accent: Color,
    onActiveIndexChange: (Int) -> Unit,
    onSelect: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val spacing = with(density) { 132.dp.toPx() }
    val dashWidth = 64.dp
    val dashHeight = 20.dp
    val dashWidthPx = with(density) { dashWidth.toPx() }
    val dashHeightPx = with(density) { dashHeight.toPx() }
    val cardWidth = 252.dp
    val cardHeight = 156.dp
    val cardWidthPx = with(density) { cardWidth.toPx() }
    val cardHeightPx = with(density) { cardHeight.toPx() }
    val railInset = with(density) { 104.dp.toPx() }
    val flyPx = with(density) { 210.dp.toPx() }
    val archPx = with(density) { 58.dp.toPx() }

    val offset = remember { Animatable(0f) }
    val arc = remember { Animatable(1f) }
    val commit = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var committing by remember { mutableStateOf(false) }
    var displayedIndex by remember { mutableStateOf(activeIndex) }
    var outgoingPreset by remember { mutableStateOf<WallpaperPreset?>(null) }
    var fromSide by remember { mutableStateOf(1f) }
    val draggingState = rememberUpdatedState(dragging)
    val activeState = rememberUpdatedState(onActiveIndexChange)
    val selectState = rememberUpdatedState(onSelect)
    val lastIndex = (presets.size - 1).coerceAtLeast(0)
    val heroPreset = presets.getOrNull(activeIndex) ?: presets.firstOrNull()
    // pointerInput(Unit) keeps its lambda for the selector's lifetime, so the
    // apply tap must read the live index instead of the initial composition.
    val activeIndexState = rememberUpdatedState(activeIndex)
    val heroPresetState = rememberUpdatedState(heroPreset)

    LaunchedEffect(activeIndex) {
        if (activeIndex != displayedIndex) {
            fromSide = if (activeIndex > displayedIndex) 1f else -1f
            outgoingPreset = presets.getOrNull(displayedIndex)
            displayedIndex = activeIndex
            // Each new selection flies in from the side it came from instead
            // of teleporting to the middle of the screen.
            arc.snapTo(0f)
            arc.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
        if (!draggingState.value) offset.animateTo(-activeIndex.toFloat(), switcherSpring())
    }

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val centerX = widthPx / 2f
        val centerY = heightPx / 2f
        val railY = heightPx - railInset
        val cardBottom = centerY + cardHeightPx / 2f

        // Only the two neighboring ticks stay lit. A faint rail implies the
        // rest of the strip continues past the screen edges.
        val arcPath = Path().apply {
            val bend = with(density) { 46.dp.toPx() }
            val lift = with(density) { 58.dp.toPx() }
            moveTo(centerX, railY)
            cubicTo(
                centerX + bend, railY - lift,
                centerX - bend, cardBottom + lift,
                centerX, cardBottom,
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White.copy(alpha = 0.1f),
                start = Offset(0f, railY),
                end = Offset(widthPx, railY),
                strokeWidth = with(density) { 1.dp.toPx() },
            )
            drawPath(
                path = arcPath,
                color = accent.copy(alpha = 0.28f),
                style = Stroke(width = with(density) { 2.dp.toPx() }),
            )
        }

        // Empty slot where the selected tick used to sit.
        Box(
            Modifier
                .offset {
                    IntOffset(
                        (centerX - dashWidthPx / 2f).roundToInt(),
                        (railY - dashHeightPx / 2f).roundToInt(),
                    )
                }
                .size(dashWidth, dashHeight)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.1f))
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(50)),
        )

        presets.forEachIndexed { index, preset ->
            val relative = index + offset.value
            val distance = abs(relative)
            if (distance < 0.55f || distance > 1.5f) return@forEachIndexed
            val tickX = centerX + relative * spacing
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (tickX - dashWidthPx / 2f).roundToInt(),
                            (railY - dashHeightPx / 2f).roundToInt(),
                        )
                    }
                    .size(dashWidth, dashHeight)
                    .graphicsLayer {
                        alpha = (1f - abs(distance - 1f) * 1.4f).coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(50))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50),
                    )
            ) {
                WallpaperPreview(preset.source, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(accent.copy(alpha = 0.12f)))
            }
        }

        outgoingPreset?.let { preset ->
            TickerCard(
                preset = preset,
                accent = accent,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (centerX - cardWidthPx / 2f).roundToInt(),
                            (centerY - cardHeightPx / 2f).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        val t = arc.value
                        val s = 1f - 0.22f * t
                        alpha = (1f - t).coerceAtLeast(0f)
                        scaleX = s
                        scaleY = s
                        translationX = -fromSide * t * with(density) { 34.dp.toPx() }
                        translationY = t * with(density) { 70.dp.toPx() }
                        cameraDistance = 12f * density.density
                    }
                    .zIndex(2f)
                    .size(cardWidth, cardHeight),
            )
        }

        heroPreset?.let { preset ->
            TickerCard(
                preset = preset,
                accent = accent,
                showApplyHint = true,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (centerX - cardWidthPx / 2f).roundToInt(),
                            (centerY - cardHeightPx / 2f).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        val eased = arc.value.coerceIn(0f, 1f)
                        val bow = sin((eased * PI).toDouble()).toFloat() * archPx
                        val baseX = fromSide * flyPx * (1f - eased)
                        val baseY = (railY - centerY) * (1f - eased) - bow
                        val c = commit.value
                        val puff = if (c <= 1f) {
                            1f + 0.075f * c
                        } else {
                            (1.075f - 1.055f * (c - 1f)).coerceAtLeast(0.02f)
                        }
                        val commitAlpha = if (c <= 1f) 1f else (1f - (c - 1f)).coerceAtLeast(0f)
                        // Almost no travel: the card collapses into the wallpaper
                        // underneath instead of sliding down the screen.
                        val drop = if (c <= 1f) 0f else (c - 1f) * with(density) { 12.dp.toPx() }
                        translationX = baseX
                        translationY = baseY + drop
                        val scale = (0.22f + 0.78f * eased) * puff
                        scaleX = scale
                        scaleY = scale
                        alpha = eased * commitAlpha
                        rotationZ = fromSide * 18f * (1f - eased)
                        cameraDistance = 12f * density.density
                    }
                    .zIndex(3f)
                    .size(cardWidth, cardHeight),
            )
        }

        Text(
            text = stringResource(R.string.wallpaper_drag_line_tap_center),
            color = Color.White.copy(alpha = 0.42f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 44.dp),
        )

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { position ->
                        if (committing) return@detectTapGestures
                        val center = Offset(centerX, centerY)
                        val currentIndex = activeIndexState.value
                        if (heroPresetState.value != null &&
                            (position - center).getDistance() <= cardWidthPx * 0.42f
                        ) {
                            committing = true
                            view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
                            scope.launch {
                                commit.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
                                commit.animateTo(2f, tween(300, easing = FastOutSlowInEasing))
                                selectState.value(currentIndex, center)
                            }
                            return@detectTapGestures
                        }
                        if (position.y >= centerY) {
                            val relative = (position.x - centerX) / spacing - offset.value
                            activeState.value(relative.roundToInt().coerceIn(0, lastIndex))
                        }
                    }
                }
                .pointerInput(Unit) {
                    var lastDetent = (-offset.value).roundToInt().coerceIn(0, lastIndex)
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            if (committing) return@detectHorizontalDragGestures
                            val next = (offset.value + amount / spacing).coerceIn(
                                -lastIndex.toFloat() - 0.2f,
                                0.2f,
                            )
                            scope.launch { offset.snapTo(next) }
                            val snapped = (-next).roundToInt().coerceIn(0, lastIndex)
                            if (snapped != lastDetent) {
                                lastDetent = snapped
                                activeState.value(snapped)
                                view.performHapticFeedback(
                                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK,
                                )
                            }
                        },
                        onDragEnd = {
                            dragging = false
                            val target = (-offset.value).roundToInt().coerceIn(0, lastIndex)
                            activeState.value(target)
                            view.performHapticFeedback(
                                HapticFeedbackConstants.SEGMENT_FREQUENT_TICK,
                            )
                            scope.launch { offset.animateTo(-target.toFloat(), switcherSpring()) }
                        },
                        onDragCancel = {
                            dragging = false
                            val target = (-offset.value).roundToInt().coerceIn(0, lastIndex)
                            activeState.value(target)
                            scope.launch { offset.animateTo(-target.toFloat(), switcherSpring()) }
                        },
                    )
                },
        )
    }
}

/** Quick layout switcher shown over any of the wallpaper selectors. */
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

/** Top-center action that starts the local subject-segmentation flow. */
@Composable
fun DepthActionChip(
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.92f))
            .border(0.75.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.wallpaper_make_depth),
            color = Color(0xFF0B101B),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
