package frqme.isa.nori.drawer

import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RuntimeShader
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val DUOTONE_AGSL = """
    uniform float2 uResolution;
    uniform float3 uColorA;
    uniform float3 uColorB;

    half4 main(float2 xy) {
        float t = clamp((xy.x + xy.y) / (uResolution.x + uResolution.y), 0.0, 1.0);
        return half4(mix(uColorA, uColorB, t), 1.0);
    }
"""

/**
 * Draws an app icon through an AGSL duotone gradient, masked by the icon's
 * own alpha. The two colors come from the active wallpaper palette.
 */
@Composable
fun DuotoneIcon(
    icon: Drawable,
    colorA: Color,
    colorB: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 52.dp,
) {
    val density = LocalDensity.current
    val shader = remember { RuntimeShader(DUOTONE_AGSL) }
    val iconBitmap = remember(icon, density, iconSize) {
        val px = with(density) { iconSize.toPx().roundToInt().coerceAtLeast(1) }
        icon.toImageBitmap(px)
    }

    Canvas(modifier) {
        shader.setFloatUniform("uResolution", floatArrayOf(size.width, size.height))
        shader.setFloatUniform("uColorA", floatArrayOf(colorA.red, colorA.green, colorA.blue))
        shader.setFloatUniform("uColorB", floatArrayOf(colorB.red, colorB.green, colorB.blue))

        drawRect(brush = ShaderBrush(shader), size = size)
        drawImage(iconBitmap, blendMode = BlendMode.DstIn)
    }
}

private fun Drawable.toImageBitmap(sizePx: Int) = Bitmap
    .createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    .also { bitmap ->
        bounds = Rect(0, 0, sizePx, sizePx)
        draw(android.graphics.Canvas(bitmap))
    }
    .asImageBitmap()
