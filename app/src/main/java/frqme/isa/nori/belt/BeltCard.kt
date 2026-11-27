package frqme.isa.nori.belt

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import frqme.isa.nori.wallpaper.PaletteExtractor
import frqme.isa.nori.wallpaper.WallpaperPreview
import frqme.isa.nori.wallpaper.WallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One skewed preset card on the belt. The floating pill shows the extracted
 * HCT color dots so legibility can be judged at a glance.
 */
@Composable
fun BeltCard(
    preset: WallpaperPreset,
    isCentered: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette by produceState(initialValue = emptyList<Int>(), key1 = preset) {
        value = withContext(Dispatchers.Default) {
            PaletteExtractor.forPreset(context, preset)
        }
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (isCentered) 0.72f else 0.28f),
                    accent.copy(alpha = if (isCentered) 0.9f else 0.35f),
                ),
            ),
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            WallpaperPreview(
                source = preset.source,
                modifier = Modifier.fillMaxSize(),
            )
            // Frosted sheen so the preview reads as a glass card, not a flat image.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = if (isCentered) 0.04f else 0.14f)),
            )

            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 14.dp),
            ) {
                Text(
                    text = preset.name,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Medium,
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    palette.take(4).forEach { argb ->
                        Box(
                            Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.65f),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
        }
    }
}
