package frqme.isa.nori.folders

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import frqme.isa.nori.R

/**
 * Home-screen folder preview, the way Launcher3/Murine draw it: up to four
 * icons in a 2x2 block, sized off the tile so it stays correct when the folder
 * is resized. One or two apps get a larger, centred row instead of a lonely
 * top-left slot.
 */
@Composable
fun FolderPreview(
    icons: List<ImageBitmap>,
    iconCorner: Float,
    modifier: Modifier = Modifier,
) {
    val shown = icons.take(4)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val gap = maxWidth * 0.07f
        if (shown.isEmpty()) {
            Image(
                painter = painterResource(R.drawable.ic_folder),
                contentDescription = null,
                alpha = 0.42f,
                modifier = Modifier.size(maxWidth * 0.46f),
            )
        } else {
            val iconSize = if (shown.size == 1) maxWidth * 0.56f else maxWidth * 0.42f
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                shown.chunked(2).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        row.forEach { bmp ->
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(iconSize)
                                    .clip(RoundedCornerShape(iconCorner.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}
