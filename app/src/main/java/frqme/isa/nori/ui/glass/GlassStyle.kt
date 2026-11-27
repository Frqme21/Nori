package frqme.isa.nori.ui.glass

import androidx.compose.ui.graphics.Color

/**
 * A complete "rice" glass recipe. Corner radius ranges from brutalist 4dp to
 * super-ellipse 28dp; blur/opacity/grain are all independently tunable.
 * The wash is deliberately neutral so it never paints a wallpaper-colored
 * tint over the middle of the screen.
 */
data class GlassStyle(
    val cornerRadiusDp: Float = 18f,
    val blurRadiusDp: Float = 12f,
    val tint: Color = Color.White,
    val tintAlpha: Float = 0.1f,
    val borderColors: List<Color> = listOf(Color.White, Color.White),
    val grainIntensity: Float = 0.05f,
)

fun glassStyleFor(
    accent: Color,
    blurRadius: Float,
    cornerRadius: Float = 18f,
): GlassStyle = GlassStyle(
    cornerRadiusDp = cornerRadius,
    blurRadiusDp = blurRadius,
    tint = Color.White,
    tintAlpha = 0.06f,
    borderColors = listOf(
        Color.White.copy(alpha = 0.65f),
        accent.copy(alpha = 0.85f),
    ),
    grainIntensity = 0.05f,
)
