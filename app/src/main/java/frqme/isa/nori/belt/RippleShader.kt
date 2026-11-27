package frqme.isa.nori.belt

import android.graphics.RuntimeShader
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush

private const val RIPPLE_AGSL = """
    uniform float2 resolution;
    uniform float2 center;
    uniform float progress;
    uniform float3 tint;

    half4 main(float2 fragCoord) {
        float d = distance(fragCoord, center);
        float radius = progress * length(resolution) * 0.62;
        float ring = 1.0 - smoothstep(0.0, 64.0, abs(d - radius));
        float alpha = ring * (1.0 - progress) * 0.75;
        return half4(tint, alpha);
    }
"""

/**
 * AGSL ripple fired when a belt card is committed. Uniforms are animated by
 * Compose so the effect is seek-safe and deterministic.
 */
@Composable
fun SelectionRipple(
    trigger: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val shader = remember { RuntimeShader(RIPPLE_AGSL) }
    val progress = remember { mutableFloatStateOf(1f) }

    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        progress.floatValue = 0f
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520),
        ) { value, _ -> progress.floatValue = value }
    }

    Canvas(modifier) {
        shader.setFloatUniform("resolution", size.width, size.height)
        shader.setFloatUniform("center", size.width / 2f, size.height / 2f)
        shader.setFloatUniform("progress", progress.floatValue)
        shader.setFloatUniform("tint", color.red, color.green, color.blue)
        drawRect(brush = ShaderBrush(shader))
    }
}
