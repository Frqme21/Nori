package frqme.isa.nori.ui.home

import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import frqme.isa.nori.R
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.drawer.launchApp
import frqme.isa.nori.settings.IconPackStyle
import frqme.isa.nori.ui.press.pressScale
import frqme.isa.nori.wallpaper.WallpaperPreset
import kotlin.math.roundToInt

fun dockEntries(apps: List<AppInfo>, settings: DockSettings): List<AppInfo?> {
    val byPackage = apps.associateBy { it.packageName }
    val filled = settings.packages.mapNotNull { byPackage[it] }.take(settings.slotCount)
    return filled + List(settings.slotCount - filled.size) { null }
}

/** Normal home pill: tap an icon to launch, long-press the pill to edit. */
@Composable
fun HomeDock(
    apps: List<AppInfo>,
    settings: DockSettings,
    preset: WallpaperPreset,
    hazeState: HazeState,
    iconPack: IconPackStyle = IconPackStyle.SYSTEM,
    iconRadius: Float = 14f,
    packPackage: String? = null,
    modifier: Modifier = Modifier,
    onBounds: (Rect) -> Unit = {},
    onEditRequest: () -> Unit = {},
) {
    val context = LocalContext.current
    GlassDockPill(
        entries = dockEntries(apps, settings),
        settings = settings,
        preset = preset,
        hazeState = hazeState,
        blurRadius = settings.blur,
        editing = false,
        iconPack = iconPack,
        iconRadius = iconRadius,
        packPackage = packPackage,
        modifier = modifier,
        onBounds = onBounds,
        onAppClick = { _, app -> launchApp(context, app) },
        onLongPress = onEditRequest,
    )
}

/**
 * Shared glass pill. In edit mode icons can be tapped to remove and dragged
 * left/right to reorder; empty slots are dashed placeholders.
 */
@Composable
fun GlassDockPill(
    entries: List<AppInfo?>,
    settings: DockSettings,
    editing: Boolean,
    preset: WallpaperPreset? = null,
    hazeState: HazeState,
    blurRadius: Float = 0f,
    iconPack: IconPackStyle = IconPackStyle.SYSTEM,
    iconRadius: Float = 14f,
    packPackage: String? = null,
    modifier: Modifier = Modifier,
    onBounds: (Rect) -> Unit = {},
    onAppClick: (Int, AppInfo) -> Unit = { _, _ -> },
    onEmptyClick: () -> Unit = {},
    onReorder: (Int, Int) -> Unit = { _, _ -> },
    onLongPress: () -> Unit = {},
) {
    val density = LocalDensity.current
    val shape = RoundedCornerShape(settings.radius.dp)
    var draggingIndex by remember { mutableIntStateOf(-1) }
    val pitchPx = with(density) { (44.dp + 14.dp).toPx() }

    Box(
        modifier
            .height(72.dp)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.2f),
            )
            .border(
                width = 0.75.dp,
                color = Color.White.copy(alpha = (settings.opacity * 1.25f).coerceIn(0.06f, 0.34f)),
                shape = shape,
            )
            .pointerInput(onLongPress, editing) {
                if (!editing) {
                    detectTapGestures(onLongPress = { onLongPress() })
                }
            }
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                val size = coordinates.size
                onBounds(
                    Rect(
                        position.x.toInt(),
                        position.y.toInt(),
                        (position.x + size.width).toInt(),
                        (position.y + size.height).toInt(),
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        // Haze samples the real wallpaper source behind this pill, so the
        // Backdrop blur slider now changes the actual frosted background.
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = Color.Transparent,
                        tint = HazeTint(Color.White.copy(alpha = settings.opacity)),
                        blurRadius = blurRadius.dp,
                        noiseFactor = 0f,
                    ),
                ),
        )

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            entries.forEachIndexed { index, app ->
                // Empty placeholders only exist while customizing.
                if (app == null && !editing) return@forEachIndexed
                if (app != null) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .pressScale(enabled = !editing)
                            .graphicsLayer {
                                alpha = if (draggingIndex == index) 0.35f else 1f
                                val lift = if (draggingIndex == index) 1.12f else 1f
                                scaleX = lift
                                scaleY = lift
                            }
                            .pointerInput(editing, index, settings.slotCount) {
                                if (!editing) return@pointerInput
                                var totalX = 0f
                                detectDragGestures(
                                    onDragStart = { draggingIndex = index },
                                    onDrag = { change, amount ->
                                        totalX += amount.x
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        val delta = (totalX / pitchPx).roundToInt()
                                        val target =
                                            (index + delta).coerceIn(0, settings.slotCount - 1)
                                        if (target != index) onReorder(index, target)
                                        draggingIndex = -1
                                    },
                                    onDragCancel = { draggingIndex = -1 },
                                )
                            }
                            .pointerInput(index, editing, onLongPress, onAppClick) {
                                detectTapGestures(
                                    onTap = { onAppClick(index, app) },
                                    // In edit mode a tap removes the app; long
                                    // press is only for entering edit mode.
                                    onLongPress = { if (!editing) onLongPress() },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = app.displayIcon(iconPack, packPackage),
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(iconRadius.dp)),
                        )
                        if (editing) {
                            Box(
                                Modifier
                                    .align(Alignment.TopStart)
                                    .size(20.dp)
                                    .background(
                                        Color(0xFFEF4444),
                                        RoundedCornerShape(50),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.dock_remove),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .border(
                                width = 1.5.dp,
                                color = Color.White.copy(alpha = 0.32f),
                                shape = RoundedCornerShape(13.dp),
                            )
                            .background(
                                Color.White.copy(alpha = 0.05f),
                                RoundedCornerShape(13.dp),
                            )
                            .clickable(enabled = editing) { onEmptyClick() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = stringResource(R.string.dock_add), color = Color.White.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}
