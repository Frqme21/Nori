package frqme.isa.nori.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.audio.VISUALIZER_BANDS
import frqme.isa.nori.audio.VisualizerState
import frqme.isa.nori.audio.VisualizerStatus
import frqme.isa.nori.ui.glass.NoriGlassCard

/**
 * Live system audio drawn on a hardware-accelerated Compose Canvas.
 *
 * The band arrays are read inside the draw scope, so a new FFT frame repaints
 * without recomposing the widget.
 */
@Composable
internal fun VisualizerWidget(
    item: WidgetItem,
    accent: Color,
    state: VisualizerState,
    hazeState: HazeState,
    selected: Boolean,
) {
    val chart: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                when (item.visualizerShape) {
                    VisualizerShape.BARS -> drawBars(state, accent)
                    VisualizerShape.MIRROR -> drawMirror(state, accent)
                    VisualizerShape.WAVE -> drawWave(state, accent)
                }
            }
            val prompt: Pair<String, () -> Unit>? = when {
                state.status == VisualizerStatus.NO_PERMISSION ->
                    "Tap for audio access" to state::enableAudio
                state.projectionNeeded && !state.projectionActive ->
                    "Enable system audio capture" to state::enableSystemAudio
                else -> null
            }
            if (prompt != null) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(onClick = prompt.second)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = prompt.first,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }

    when (item.visualizerBackground) {
        VisualizerBackground.NONE -> Box(Modifier.fillMaxSize()) { chart() }

        VisualizerBackground.GLOW -> NoriGlassCard(
            hazeState = hazeState,
            shape = when (item.shape) {
                WidgetShape.SOFT -> RoundedCornerShape(item.cornerRadius.dp)
                WidgetShape.SQUARE -> RoundedCornerShape(
                    (item.cornerRadius * 0.25f).dp.coerceAtMost(6.dp),
                )
                WidgetShape.PILL -> RoundedCornerShape(50)
            },
            tint = Color(0xFF0B1220),
            opacity = 0.38f + if (selected) 0.05f else 0f,
            blurRadius = 18.dp,
            accent = accent,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Bass-reactive radial glow behind the spectrum.
            Canvas(Modifier.matchParentSize()) {
                val bass = state.bass
                val radius = this.size.minDimension * (0.55f + bass * 0.6f)
                val center = Offset(this.size.width / 2f, this.size.height + radius * 0.35f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.10f + bass * 0.30f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            }
            chart()
        }
    }
}

private fun DrawScope.barGeometry(): Pair<Float, Float> {
    val inset = 10.dp.toPx()
    val left = inset
    val width = (size.width - inset * 2f).coerceAtLeast(1f)
    val slot = width / VISUALIZER_BANDS
    return left to slot
}

private fun DrawScope.drawBars(state: VisualizerState, accent: Color) {
    val bands = state.bands
    val peaks = state.peaks
    val (left, slot) = barGeometry()
    val top = 14.dp.toPx()
    // Bars grow up from the widget's bottom edge, not a middle baseline.
    val bottom = size.height
    val usable = (bottom - top).coerceAtLeast(1f)
    val barWidth = (slot * 0.62f).coerceAtLeast(1.5f)
    val brush = Brush.verticalGradient(
        colors = listOf(accent, accent.copy(alpha = 0.34f)),
        startY = top,
        endY = bottom,
    )
    for (i in bands.indices) {
        val value = bands[i]
        // Straight linear mapping: no base height, no curve.
        val height = value * usable
        if (height <= 0f) continue
        val x = left + i * slot + (slot - barWidth) / 2f
        drawRoundRect(
            brush = brush,
            topLeft = Offset(x, bottom - height),
            size = Size(barWidth, height),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )
        val peak = peaks[i]
        if (peak > 0.02f) {
            val dotY = bottom - (peak * usable).coerceAtMost(usable) - 4.dp.toPx()
            drawCircle(
                color = accent.copy(alpha = 0.9f),
                radius = (barWidth * 0.34f).coerceAtLeast(1f),
                center = Offset(x + barWidth / 2f, dotY),
            )
        }
    }
}

private fun DrawScope.drawMirror(state: VisualizerState, accent: Color) {
    val bands = state.bands
    val (left, slot) = barGeometry()
    val middle = size.height / 2f
    val halfHeight = (middle - 14.dp.toPx()).coerceAtLeast(1f)
    val barWidth = (slot * 0.62f).coerceAtLeast(1.5f)
    val brush = Brush.verticalGradient(
        colors = listOf(
            accent.copy(alpha = 0.42f),
            accent,
            accent.copy(alpha = 0.42f),
        ),
        startY = middle - halfHeight,
        endY = middle + halfHeight,
    )
    for (i in bands.indices) {
        val value = bands[i]
        val height = value * halfHeight
        if (height <= 0f) continue
        val x = left + i * slot + (slot - barWidth) / 2f
        drawRoundRect(
            brush = brush,
            topLeft = Offset(x, middle - height),
            size = Size(barWidth, height * 2f),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )
    }
}

private fun DrawScope.drawWave(state: VisualizerState, accent: Color) {
    val bands = state.bands
    if (bands.isEmpty()) return
    val inset = 10.dp.toPx()
    val top = 14.dp.toPx()
    // Same bottom anchor as the bars: the ridge rises from the widget floor
    // and the fill drops back down to it.
    val bottom = size.height
    val usable = (bottom - top).coerceAtLeast(1f)
    val span = (size.width - inset * 2f).coerceAtLeast(1f)
    val step = span / bands.size

    // Two extra anchors keep the ridge pinned to the widget edges.
    val points = ArrayList<Offset>(bands.size + 2)
    points.add(Offset(inset, bottom - bands[0] * usable))
    bands.forEachIndexed { index, value ->
        points.add(Offset(inset + (index + 0.5f) * step, bottom - value * usable))
    }
    points.add(Offset(inset + span, bottom - bands[bands.size - 1] * usable))

    val ridge = ridgePath(points, baseline = null)
    val fill = ridgePath(points, baseline = bottom)
    drawPath(
        path = fill,
        brush = Brush.verticalGradient(
            colors = listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.02f)),
            startY = bottom - usable,
            endY = bottom,
        ),
    )
    drawPath(
        path = ridge,
        color = accent.copy(alpha = 0.95f),
        style = Stroke(
            width = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

/**
 * Catmull-Rom through [points], converted to cubic Beziers. With a [baseline]
 * the same curve is closed into a shape that fills underneath the ridge.
 */
private fun ridgePath(points: List<Offset>, baseline: Float?): Path = Path().apply {
    moveTo(points[0].x, points[0].y)
    for (i in 0 until points.size - 1) {
        val p0 = points[(i - 1).coerceAtLeast(0)]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[(i + 2).coerceAtMost(points.size - 1)]
        cubicTo(
            p1.x + (p2.x - p0.x) / 6f,
            p1.y + (p2.y - p0.y) / 6f,
            p2.x - (p3.x - p1.x) / 6f,
            p2.y - (p3.y - p1.y) / 6f,
            p2.x,
            p2.y,
        )
    }
    if (baseline != null) {
        lineTo(points.last().x, baseline)
        lineTo(points.first().x, baseline)
        close()
    }
}
