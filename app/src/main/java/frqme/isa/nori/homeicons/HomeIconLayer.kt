package frqme.isa.nori.homeicons

import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.drawer.launchApp
import frqme.isa.nori.settings.IconPackStyle

@Composable
fun HomeIconLayer(
    items: List<HomeIconItem>,
    apps: List<AppInfo>,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onBounds: (List<Rect>) -> Unit = {},
) {
    if (!enabled) return
    val context = LocalContext.current
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val onBoundsState = rememberUpdatedState(onBounds)
    LaunchedEffect(Unit) {
        snapshotFlow { bounds.keys.toList().associateWith { key -> bounds[key] } }
            .collect { map -> onBoundsState.value(map.values.filterNotNull()) }
    }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .padding(bottom = 340.dp),
    ) {
        val cellWidth: Dp = maxWidth / HOME_ICON_COLUMNS
        val cellHeight: Dp = maxHeight / HOME_ICON_ROWS
        items.forEach { item ->
            val app = apps.firstOrNull { it.packageName == item.packageName }
            val sizeW = cellWidth * item.width - 6.dp
            val sizeH = cellHeight * item.height - 6.dp
            Box(
                Modifier
                    .offset(
                        x = cellWidth * item.column + 3.dp,
                        y = cellHeight * item.row + 3.dp,
                    )
                    .size(sizeW, sizeH)
                    .onGloballyPositioned { coordinates ->
                        val pos = coordinates.positionInRoot()
                        val s = coordinates.size
                        bounds[item.id] = Rect(
                            pos.x.toInt(),
                            pos.y.toInt(),
                            (pos.x + s.width).toInt(),
                            (pos.y + s.height).toInt(),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (app == null) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(iconRadius.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(iconRadius.dp)),
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { launchApp(context, app) },
                    ) {
                        Image(
                            bitmap = app.displayIcon(iconPack, packPackage),
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(iconRadius.dp)),
                        )
                        Text(
                            text = app.label,
                            color = Color.White,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
