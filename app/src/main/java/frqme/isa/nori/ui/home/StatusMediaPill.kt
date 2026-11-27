package frqme.isa.nori.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialkolor.hct.Hct
import frqme.isa.nori.ui.glass.GlassContainer
import frqme.isa.nori.ui.glass.glassStyleFor

/**
 * The floating Android-native pill: battery arc, live throughput, media
 * visualizer bars and quick-toggle dots, all inside an adaptive glass frame.
 */
@Composable
fun StatusMediaPill(
    palette: List<Int>,
    modifier: Modifier = Modifier,
) {
    val battery = rememberBatteryState()
    val speed = rememberNetworkSpeed()
    val mediaPlaying = rememberMediaPlaying()
    val quick = rememberQuickState()

    val accent = palette.firstOrNull()?.let { Color(it) } ?: Color.White
    val contentColor = if (palette.firstOrNull()?.let { Hct.fromInt(it).tone > 55.0 } == true) {
        Color(0xFF0B0F14)
    } else {
        Color(0xFFF8FAFC)
    }

    GlassContainer(
        style = glassStyleFor(accent, blurRadius = 10f, cornerRadius = 26f)
            .copy(tintAlpha = 0.16f, grainIntensity = 0f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BatteryArc(state = battery, color = accent, modifier = Modifier.size(22.dp))
            Text(text = speed, color = contentColor, fontSize = 11.sp)
            MediaBars(active = mediaPlaying, color = accent)
            Box(
                Modifier
                    .size(width = 1.dp, height = 16.dp)
                    .background(contentColor.copy(alpha = 0.25f)),
            )
            QuickDots(state = quick)
        }
    }
}

@Composable
private fun BatteryArc(
    state: BatteryState,
    color: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier) {
        val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        val startAngle = 135f
        val sweep = 270f

        drawArc(
            color = color.copy(alpha = 0.25f),
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            style = stroke,
        )
        if (state.level >= 0) {
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweep * state.level / 100f,
                useCenter = false,
                style = stroke,
            )
        }
        if (state.isCharging) {
            drawCircle(
                color = Color(0xFF34D399),
                radius = 2.5.dp.toPx(),
                center = Offset(size.width / 2f, size.height / 2f),
            )
        }
    }
}

@Composable
private fun MediaBars(
    active: Boolean,
    color: Color,
) {
    val transition = rememberInfiniteTransition(label = "media-bars")
    val bars = (0..3).map { index ->
        transition.animateFloat(
            initialValue = 4f,
            targetValue = 15f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 420 + index * 130,
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar-$index",
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        bars.forEach { heightState ->
            val barHeight = if (active) heightState.value else 4f
            Box(
                Modifier
                    .width(3.dp)
                    .height(barHeight.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        color.copy(alpha = if (active) 0.95f else 0.35f),
                    ),
            )
        }
    }
}

@Composable
private fun QuickDots(state: QuickState) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Dot(active = state.wifi, color = Color(0xFF60A5FA))
        Dot(active = state.sound, color = Color(0xFF34D399))
        Dot(active = state.powerSave, color = Color(0xFFFBBF24))
    }
}

@Composable
private fun Dot(
    active: Boolean,
    color: Color,
) {
    Box(
        Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = if (active) 1f else 0.22f)),
    )
}
