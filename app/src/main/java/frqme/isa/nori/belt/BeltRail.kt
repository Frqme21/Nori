package frqme.isa.nori.belt

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import frqme.isa.nori.R

/**
 * Vertical glass rail shown only while the belt is open. It lives on the side
 * opposite the belt and follows the same animated side value, so a flip slides
 * the rail across instead of jumping.
 */
@Composable
fun BeltRail(
    hazeState: HazeState,
    side: () -> Float,
    progress: () -> Float,
    accent: Color,
    onSettings: () -> Unit,
    onFlip: () -> Unit,
    onWallpapers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val railShape = RoundedCornerShape(28.dp)

    BoxWithConstraints(modifier) {
        val widthPx = with(density) { maxWidth.toPx() }
        val railWidthPx = with(density) { 84.dp.toPx() }
        val edgePx = with(density) { 14.dp.toPx() }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(84.dp)
                .graphicsLayer {
                    // side: +1 = belt right, -1 = belt left. Rail is opposite.
                    val beltSide = side().coerceIn(-1f, 1f)
                    val rightBelt = (beltSide + 1f) / 2f
                    val leftRailX = edgePx
                    val rightRailX = widthPx - railWidthPx - edgePx
                    translationX = leftRailX + (1f - rightBelt) * (rightRailX - leftRailX)

                    val p = progress().coerceIn(0f, 1f)
                    alpha = p
                    translationY = (1f - p) * 18f
                    val scale = 0.92f + 0.08f * p
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 16.dp,
                    shape = railShape,
                    ambientColor = Color.Black.copy(alpha = 0.32f),
                    spotColor = Color.Black.copy(alpha = 0.2f),
                )
                .clip(railShape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = Color.Transparent,
                        tint = HazeTint(Color(0xFF111827).copy(alpha = 0.3f)),
                        blurRadius = 18.dp,
                        noiseFactor = 0f,
                    ),
                )
                .border(0.75.dp, Color.White.copy(alpha = 0.2f), railShape)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RailButton(
                icon = R.drawable.ic_rail_settings,
                label = "Settings",
                tint = Color.White,
                onClick = onSettings,
            )
            RailButton(
                icon = R.drawable.ic_rail_flip,
                label = "Flip",
                tint = accent,
                onClick = onFlip,
            )
            RailButton(
                icon = R.drawable.ic_rail_wallpaper,
                label = "Wallpapers",
                tint = Color.White,
                onClick = onWallpapers,
            )
        }
    }
}

@Composable
private fun RailButton(
    @DrawableRes icon: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(icon),
                contentDescription = label,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(tint),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}
