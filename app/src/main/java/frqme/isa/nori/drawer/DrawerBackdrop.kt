package frqme.isa.nori.drawer

import android.graphics.RuntimeShader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush

private const val FROSTED_GLASS_AGSL = """
    uniform float2 uResolution;
    uniform float3 uTop;
    uniform float3 uBottom;
    uniform float uAlpha;

    half4 main(float2 xy) {
        float t = clamp(xy.y / max(uResolution.y, 1.0), 0.0, 1.0);
        float3 c = mix(uTop, uBottom, t * t * (3.0 - 2.0 * t));
        return half4(c, uAlpha);
    }
"""

/**
 * Frosted glass sheet: a dark neutral tint over the already-blurred wallpaper.
 * No white wash and no grain — the blur itself supplies the frost.
 */
@Composable
fun DrawerBackdrop(
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val shader = remember { RuntimeShader(FROSTED_GLASS_AGSL) }
    val top = Color(0xFF181615)
    val bottom = Color(0xFF242120)

    Canvas(modifier) {
        shader.setFloatUniform("uResolution", floatArrayOf(size.width, size.height))
        shader.setFloatUniform("uTop", floatArrayOf(top.red, top.green, top.blue))
        shader.setFloatUniform("uBottom", floatArrayOf(bottom.red, bottom.green, bottom.blue))
        shader.setFloatUniform("uAlpha", alpha)
        drawRect(brush = ShaderBrush(shader), size = size)
    }
}
