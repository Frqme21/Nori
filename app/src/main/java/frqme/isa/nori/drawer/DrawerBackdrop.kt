package frqme.isa.nori.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Frosted glass sheet: a dark neutral tint over the already-blurred wallpaper.
 * A plain vertical gradient is enough here — keeping the wallpaper blur as the
 * only expensive visual effect avoids an extra full-screen shader pass.
 */
@Composable
fun DrawerBackdrop(
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val top = Color(0xFF181615).copy(alpha = alpha)
    val bottom = Color(0xFF242120).copy(alpha = alpha)
    Box(
        modifier.background(
            Brush.verticalGradient(listOf(top, bottom)),
        ),
    )
}
